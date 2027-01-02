#import <AppKit/AppKit.h>
#import <AVFoundation/AVFoundation.h>
#import <objc/runtime.h>
#import <dlfcn.h>
#import <objc/message.h>
#import "notifications.h"

// Test driver for the debug Mac app, loaded with DYLD_INSERT_LIBRARIES by scripts/mac-app-driver/mac.sh
// (docs/mac-app-driver.md). It polls $DRIVER_DIR/cmd (one command per line), renames it to cmd.running, runs it on
// the main thread inside the app, writes what it has to say to $DRIVER_DIR/out and then deletes cmd.running: with
// neither file left, the caller knows it is done.
// It never takes the user's mouse, keyboard or focus.

static NSString *directory;
static NSMutableArray *lastElements;
static NSMutableString *output;

static BOOL yes(id self, SEL _cmd) { return YES; }
static void nothing(id self, SEL _cmd) {}
static void nothingForFlag(id self, SEL _cmd, BOOL flag) {}
static BOOL yesEvent(id self, SEL _cmd, id event) { return YES; }
static NSUInteger visibleOcclusion(id self, SEL _cmd) { return NSWindowOcclusionStateVisible; }

static void say(NSString *format, ...) {
    va_list arguments;
    va_start(arguments, format);
    NSString *line = [[NSString alloc] initWithFormat:format arguments:arguments];
    va_end(arguments);
    [output appendString:line];
    [output appendString:@"\n"];
}

// Audio stays silent: the copies run unattended, beside whoever is using the Mac (or asleep next to it). Every way
// the app starts a sound is replaced, and `audio` still tells whether a player plays and where it is.
static NSHashTable *players;
static void remember(AVPlayer *player) {
    if (!players) players = [NSHashTable weakObjectsHashTable];
    [players addObject:player];
}
static void (*originalPlay)(id, SEL);
static void mutedPlay(AVPlayer *self, SEL _cmd) { remember(self); self.muted = YES; originalPlay(self, _cmd); }
static void (*originalSetRate)(id, SEL, float);
static void mutedSetRate(AVPlayer *self, SEL _cmd, float rate) { remember(self); self.muted = YES; originalSetRate(self, _cmd, rate); }
static void (*originalPlayAtRate)(id, SEL, float);
static void mutedPlayAtRate(AVPlayer *self, SEL _cmd, float rate) { remember(self); self.muted = YES; originalPlayAtRate(self, _cmd, rate); }
static void (*originalSetMuted)(id, SEL, BOOL);
static void alwaysMuted(AVPlayer *self, SEL _cmd, BOOL muted) { originalSetMuted(self, _cmd, YES); }
static BOOL (*originalAudioPlay)(id, SEL);
static BOOL silentAudioPlay(AVAudioPlayer *self, SEL _cmd) { self.volume = 0; return originalAudioPlay(self, _cmd); }
static void (*originalSpeak)(id, SEL, id);
static void silentSpeak(id self, SEL _cmd, AVSpeechUtterance *utterance) { utterance.volume = 0; originalSpeak(self, _cmd, utterance); }

static void swap(Class class, SEL selector, IMP replacement, IMP *original) {
    Method method = class_getInstanceMethod(class, selector);
    if (!method) return;
    *original = method_setImplementation(method, replacement);
}

// Each copy keeps its own preferences. An app with no sandbox writes them to the real home's
// ~/Library/Preferences/<bundle id>.plist whatever CFFIXED_USER_HOME says, so every copy would share one sign-in
// (the account's session is kept there) and one RevenueCat identity. Every defaults database the app opens gets
// the copy's suffix instead, the one opened with no name included (AppKit keeps the window's frame there, and
// StoreKit its bookkeeping). Only what a framework would keep through CFPreferences, below NSUserDefaults, can't
// be given one.
static NSString *defaultsSuffix;
static NSUserDefaults *copyDefaults;
static id copyStandardDefaults(id self, SEL _cmd) { return copyDefaults; }
static NSString *copyDomain;
static id (*originalInitWithSuiteName)(id, SEL, NSString *);
static id suffixedInitWithSuiteName(id self, SEL _cmd, NSString *suiteName) {
    // No suite is the app's own domain, as `standardUserDefaults` is.
    if (!suiteName.length) {
        suiteName = copyDomain;
    } else if (![suiteName hasSuffix:defaultsSuffix] && ![suiteName isEqualToString:NSGlobalDomain]) {
        suiteName = [suiteName stringByAppendingString:defaultsSuffix];
    }
    return originalInitWithSuiteName(self, _cmd, suiteName);
}
static id copyInit(id self, SEL _cmd) { return originalInitWithSuiteName(self, @selector(initWithSuiteName:), copyDomain); }

static void isolateDefaults(void) {
    const char *suffix = getenv("DRIVER_DEFAULTS_SUFFIX");
    if (!suffix) return;
    defaultsSuffix = [NSString stringWithUTF8String:suffix];
    Method initializer = class_getInstanceMethod([NSUserDefaults class], @selector(initWithSuiteName:));
    originalInitWithSuiteName = (id (*)(id, SEL, NSString *))method_setImplementation(initializer, (IMP)suffixedInitWithSuiteName);
    NSString *bundleIdentifier = NSBundle.mainBundle.bundleIdentifier ?: @"com.quare.bibleplanner.BiblePlanner";
    copyDomain = [bundleIdentifier stringByAppendingString:defaultsSuffix];
    copyDefaults = originalInitWithSuiteName([NSUserDefaults alloc], @selector(initWithSuiteName:), copyDomain);
    method_setImplementation(class_getInstanceMethod([NSUserDefaults class], @selector(init)), (IMP)copyInit);
    const char *account = getenv("DRIVER_TEST_ACCOUNT");
    if (account) [copyDefaults registerDefaults:@{@"TestAccount": [NSString stringWithUTF8String:account]}];
    method_setImplementation(class_getClassMethod([NSUserDefaults class], @selector(standardUserDefaults)), (IMP)copyStandardDefaults);
}

static NSWindow *windowFor(NSString *text) {
    NSInteger number = text.integerValue;
    if (number > 0) {
        NSWindow *window = [NSApp windowWithWindowNumber:number];
        if (window) return window;
        say(@"no window %ld (see wins): using the front one", (long)number);
    }
    // 0 or anything else: the frontmost sheet of the main window, or the main window itself.
    NSWindow *window = nil;
    for (NSWindow *candidate in NSApp.orderedWindows) {
        if (candidate.isVisible && candidate.canBecomeMainWindow) { window = candidate; break; }
    }
    if (!window) window = NSApp.windows.firstObject;
    while (window.attachedSheet) window = window.attachedSheet;
    return window;
}

static void listWindows(void) {
    for (NSWindow *window in NSApp.windows) {
        if (!window.isVisible) continue;
        NSRect frame = window.frame;
        say(@"%ld %s %.0fx%.0f at %.0f,%.0f \"%@\" %@%@", (long)window.windowNumber, window.isSheet ? "sheet" : "window",
            frame.size.width, frame.size.height, frame.origin.x, frame.origin.y, window.title ?: @"",
            NSStringFromClass(window.class), window.attachedSheet ? [NSString stringWithFormat:@" sheet=%ld", (long)window.attachedSheet.windowNumber] : @"");
    }
}

// A mouse down can start a tracking loop that only returns once it reads the mouse up from the event queue, so
// whatever is sent while a down is still being handled goes to the queue instead of straight to the window.
static int downDepth = 0;
static NSMutableArray<NSMenu *> *tracked;
static void sendMouse(NSWindow *window, NSEventType type, NSPoint point, NSInteger clicks) {
    NSEvent *event = [NSEvent mouseEventWithType:type location:point modifierFlags:0
                                       timestamp:NSProcessInfo.processInfo.systemUptime
                                    windowNumber:window.windowNumber context:nil eventNumber:0 clickCount:clicks pressure:1];
    if (downDepth > 0 && type != NSEventTypeMouseMoved) { [NSApp postEvent:event atStart:NO]; return; }
    BOOL isDown = type == NSEventTypeLeftMouseDown || type == NSEventTypeRightMouseDown;
    if (isDown) downDepth++;
    [window sendEvent:event];
    if (isDown) downDepth--;
}

// In the common modes, which on the main run loop include the tracking and the modal ones: the driver has to go on
// answering while a menu is open, a control tracks the mouse or an alert is up.
static void after(double milliseconds, dispatch_block_t block) {
    NSTimer *timer = [NSTimer timerWithTimeInterval:milliseconds / 1000.0 repeats:NO block:^(NSTimer *t) { block(); }];
    [NSRunLoop.mainRunLoop addTimer:timer forMode:NSRunLoopCommonModes];
}

static void click(NSWindow *window, double x, double y, NSInteger clicks, BOOL right) {
    NSPoint point = NSMakePoint(x, window.frame.size.height - y);
    [window makeKeyWindow];
    [window becomeKeyWindow];
    NSEventType down = right ? NSEventTypeRightMouseDown : NSEventTypeLeftMouseDown;
    NSEventType up = right ? NSEventTypeRightMouseUp : NSEventTypeLeftMouseUp;
    sendMouse(window, NSEventTypeMouseMoved, point, 0);
    for (NSInteger index = 1; index <= clicks; index++) {
        after((index - 1) * 180, ^{ sendMouse(window, down, point, index); });
        after((index - 1) * 180 + 110, ^{ sendMouse(window, up, point, index); });
    }
}

static void drag(NSWindow *window, double x1, double y1, double x2, double y2) {
    double height = window.frame.size.height;
    [window makeKeyWindow];
    [window becomeKeyWindow];
    after(1, ^{ sendMouse(window, NSEventTypeLeftMouseDown, NSMakePoint(x1, height - y1), 1); });
    for (int step = 1; step <= 12; step++) {
        double t = step / 12.0;
        NSPoint point = NSMakePoint(x1 + (x2 - x1) * t, height - (y1 + (y2 - y1) * t));
        after(120 + step * 25, ^{ sendMouse(window, NSEventTypeLeftMouseDragged, point, 1); });
    }
    after(120 + 13 * 25 + 80, ^{ sendMouse(window, NSEventTypeLeftMouseUp, NSMakePoint(x2, height - y2), 1); });
}

static void scroll(NSWindow *window, double x, double y, int deltaX, int deltaY) {
    NSPoint inWindow = NSMakePoint(x, window.frame.size.height - y);
    NSPoint onScreen = [window convertPointToScreen:inWindow];
    CGFloat screenHeight = NSScreen.screens.firstObject.frame.size.height;
    // A scroll goes to the view under its place on screen, so the wheel event is given the window's own place.
    // Six steps that add up to the whole distance, whatever the division leaves over.
    int steps = 6;
    for (int step = 0; step < steps; step++) {
        int stepY = deltaY * (step + 1) / steps - deltaY * step / steps;
        int stepX = deltaX * (step + 1) / steps - deltaX * step / steps;
        after(step * 30, ^{
            CGEventRef cgEvent = CGEventCreateScrollWheelEvent(NULL, kCGScrollEventUnitPixel, 2, stepY, stepX);
            CGEventSetLocation(cgEvent, CGPointMake(onScreen.x, screenHeight - onScreen.y));
            NSEvent *event = [NSEvent eventWithCGEvent:cgEvent];
            CFRelease(cgEvent);
            NSView *target = [window.contentView.superview hitTest:inWindow] ?: window.contentView;
            NSView *view = target;
            while (view && ![view isKindOfClass:[NSScrollView class]]) view = view.superview;
            [(view ?: target) scrollWheel:event];
        });
    }
}

// What keyCodeFor answers for a name it doesn't know: no key has this code, where 0 is the A key.
static const unsigned short unknownKey = 0xFFFF;

static unsigned short keyCodeFor(NSString *name, NSString **characters) {
    NSDictionary<NSString *, NSArray *> *named = @{
        @"return": @[@36, @"\r"], @"enter": @[@36, @"\r"], @"tab": @[@48, @"\t"], @"space": @[@49, @" "],
        @"delete": @[@51, @"\x7f"], @"escape": @[@53, @"\x1b"], @"esc": @[@53, @"\x1b"],
        @"left": @[@123, @"\uF702"], @"right": @[@124, @"\uF703"], @"down": @[@125, @"\uF701"], @"up": @[@126, @"\uF700"],
        @"pageup": @[@116, @"\uF72C"], @"pagedown": @[@121, @"\uF72D"], @"home": @[@115, @"\uF729"], @"end": @[@119, @"\uF72B"],
    };
    NSArray *entry = named[name.lowercaseString];
    if (entry) { *characters = entry[1]; return [entry[0] unsignedShortValue]; }
    *characters = name;
    NSDictionary<NSString *, NSNumber *> *letters = @{
        @"a": @0, @"s": @1, @"d": @2, @"f": @3, @"h": @4, @"g": @5, @"z": @6, @"x": @7, @"c": @8, @"v": @9, @"b": @11,
        @"q": @12, @"w": @13, @"e": @14, @"r": @15, @"y": @16, @"t": @17, @"1": @18, @"2": @19, @"3": @20, @"4": @21,
        @"6": @22, @"5": @23, @"=": @24, @"9": @25, @"7": @26, @"-": @27, @"8": @28, @"0": @29, @"]": @30, @"o": @31,
        @"u": @32, @"[": @33, @"i": @34, @"p": @35, @"l": @37, @"j": @38, @"k": @40, @",": @43, @"/": @44, @"n": @45,
        @"m": @46, @".": @47,
    };
    NSNumber *code = letters[name.lowercaseString];
    return code ? code.unsignedShortValue : unknownKey;
}

static BOOL knownKey(NSString *name) {
    NSString *characters = nil;
    if (keyCodeFor(name, &characters) != unknownKey) return YES;
    say(@"unknown key \"%@\": return, tab, space, delete, escape, an arrow, pageup, pagedown, home, end, or one of a-z 0-9 = - [ ] , . /", name);
    return NO;
}

static NSEventModifierFlags modifierFlags(NSString *names) {
    NSEventModifierFlags flags = 0;
    if ([names containsString:@"cmd"]) flags |= NSEventModifierFlagCommand;
    if ([names containsString:@"shift"]) flags |= NSEventModifierFlagShift;
    if ([names containsString:@"alt"]) flags |= NSEventModifierFlagOption;
    if ([names containsString:@"ctrl"]) flags |= NSEventModifierFlagControl;
    return flags;
}

static NSEvent *keyEvent(NSWindow *window, NSEventType type, NSString *name, NSEventModifierFlags flags) {
    NSString *characters = nil;
    unsigned short code = keyCodeFor(name, &characters);
    return [NSEvent keyEventWithType:type location:NSZeroPoint modifierFlags:flags
                           timestamp:NSProcessInfo.processInfo.systemUptime windowNumber:window.windowNumber context:nil
                          characters:characters charactersIgnoringModifiers:characters isARepeat:NO keyCode:code];
}

static void key(NSWindow *window, NSString *name, NSString *modifierNames) {
    if (!knownKey(name)) return;
    NSEventModifierFlags flags = modifierFlags(modifierNames);
    [window makeKeyWindow];
    NSEvent *down = keyEvent(window, NSEventTypeKeyDown, name, flags);
    if ((flags & NSEventModifierFlagCommand) && [NSApp.mainMenu performKeyEquivalent:down]) { say(@"menu took the key"); return; }
    [window becomeKeyWindow];
    // Through the app and not the window, so the app's local key monitors hear it.
    [NSApp sendEvent:down];
    after(60, ^{ [NSApp sendEvent:keyEvent(window, NSEventTypeKeyUp, name, flags)]; });
}

// Through the event queue, so NSApp.currentEvent is the key while the app handles it (a view that reads it, as the
// multi-line fields' Return does, sees nothing with `key`).
static void postKey(NSWindow *window, NSString *name, NSString *modifierNames) {
    if (!knownKey(name)) return;
    NSEventModifierFlags flags = modifierFlags(modifierNames);
    // The app hands a key from the queue to its key window, whatever window the event names.
    [window makeKeyWindow];
    [window becomeKeyWindow];
    [NSApp postEvent:keyEvent(window, NSEventTypeKeyDown, name, flags) atStart:NO];
    [NSApp postEvent:keyEvent(window, NSEventTypeKeyUp, name, flags) atStart:NO];
    say(@"posted to window %ld", (long)window.windowNumber);
}

static NSString *text(id value) {
    if (!value) return @"";
    NSString *string = [value isKindOfClass:[NSString class]] ? value : [value description];
    string = [string stringByReplacingOccurrencesOfString:@"\n" withString:@"⏎"];
    if (string.length <= 160) return string;
    // At a whole character: half of an emoji can't be written as UTF-8, and the answer's file would be lost.
    NSRange whole = [string rangeOfComposedCharacterSequencesForRange:NSMakeRange(0, 160)];
    return [[string substringWithRange:whole] stringByAppendingString:@"…"];
}

static id attribute(id element, SEL selector) {
    if (![element respondsToSelector:selector]) return nil;
    @try {
#pragma clang diagnostic push
#pragma clang diagnostic ignored "-Warc-performSelector-leaks"
        return [element performSelector:selector];
#pragma clang diagnostic pop
    } @catch (NSException *exception) { return nil; }
}

static NSHashTable *visited;

// SwiftUI's hosting views answer the older attribute API, and a window doesn't list its content view.
static NSArray *childrenOf(id element) {
    NSMutableArray *children = [NSMutableArray array];
    NSArray *modern = attribute(element, @selector(accessibilityChildren));
    if ([modern isKindOfClass:[NSArray class]]) [children addObjectsFromArray:modern];
    if (children.count == 0 && [element respondsToSelector:@selector(accessibilityAttributeValue:)]) {
        @try {
#pragma clang diagnostic push
#pragma clang diagnostic ignored "-Wdeprecated-declarations"
            NSArray *older = [element accessibilityAttributeValue:NSAccessibilityChildrenAttribute];
#pragma clang diagnostic pop
            if ([older isKindOfClass:[NSArray class]]) [children addObjectsFromArray:older];
        } @catch (NSException *exception) {}
    }
    if ([element isKindOfClass:[NSWindow class]]) {
        NSView *content = [(NSWindow *)element contentView];
        if (content && ![children containsObject:content]) [children addObject:content];
    } else if ([element isKindOfClass:[NSView class]] && children.count == 0) {
        [children addObjectsFromArray:[(NSView *)element subviews]];
    }
    NSMutableArray *fresh = [NSMutableArray array];
    for (id child in children) {
        if ([visited containsObject:child]) continue;
        [visited addObject:child];
        [fresh addObject:child];
    }
    return fresh;
}

static void dumpElement(id element, int depth, NSWindow *window, NSString *filter) {
    if (!element || depth > 60 || lastElements.count > 4000) return;
    NSString *role = attribute(element, @selector(accessibilityRole));
    NSString *label = attribute(element, @selector(accessibilityLabel));
    NSString *title = attribute(element, @selector(accessibilityTitle));
    id value = attribute(element, @selector(accessibilityValue));
    NSString *identifier = attribute(element, @selector(accessibilityIdentifier));
    NSString *help = attribute(element, @selector(accessibilityHelp));
    BOOL interesting = label.length || title.length || (value && text(value).length) ||
        [@[NSAccessibilityButtonRole, NSAccessibilityTextFieldRole, NSAccessibilityTextAreaRole, NSAccessibilityCheckBoxRole,
           NSAccessibilityPopUpButtonRole, NSAccessibilityMenuButtonRole, NSAccessibilitySliderRole, NSAccessibilityLinkRole,
           NSAccessibilityRadioButtonRole, NSAccessibilityImageRole, NSAccessibilityRowRole, NSAccessibilityCellRole,
           NSAccessibilityDisclosureTriangleRole, NSAccessibilityStaticTextRole] containsObject:role ?: @""];
    if (interesting) {
        NSRect frame = NSZeroRect;
        if ([element respondsToSelector:@selector(accessibilityFrame)]) frame = [element accessibilityFrame];
        NSRect windowFrame = window.frame;
        double x = frame.origin.x - windowFrame.origin.x;
        double y = NSMaxY(windowFrame) - NSMaxY(frame);
        BOOL enabled = [element respondsToSelector:@selector(isAccessibilityEnabled)] ? [element isAccessibilityEnabled] : YES;
        BOOL selected = [element respondsToSelector:@selector(isAccessibilitySelected)] ? [element isAccessibilitySelected] : NO;
        BOOL focused = [element respondsToSelector:@selector(isAccessibilityFocused)] ? [element isAccessibilityFocused] : NO;
        NSString *line = [NSString stringWithFormat:@"#%lu %*s%@ [%.0f,%.0f %.0fx%.0f]%@%@%@%@%@%@%@",
                          (unsigned long)lastElements.count, depth > 20 ? 20 : depth, "", [(role ?: @"-") stringByReplacingOccurrencesOfString:@"AX" withString:@""],
                          x, y, frame.size.width, frame.size.height,
                          label.length ? [NSString stringWithFormat:@" label=\"%@\"", text(label)] : @"",
                          title.length ? [NSString stringWithFormat:@" title=\"%@\"", text(title)] : @"",
                          (value && text(value).length) ? [NSString stringWithFormat:@" value=\"%@\"", text(value)] : @"",
                          identifier.length ? [NSString stringWithFormat:@" id=%@", identifier] : @"",
                          help.length ? [NSString stringWithFormat:@" help=\"%@\"", text(help)] : @"",
                          enabled ? @"" : @" DISABLED", selected ? @" SELECTED" : (focused ? @" FOCUSED" : @"")];
        if (!filter.length || [line.lowercaseString containsString:filter.lowercaseString]) say(@"%@", line);
        [lastElements addObject:element];
    }
    for (id child in childrenOf(element)) dumpElement(child, depth + 1, window, filter);
}

static void tree(NSWindow *window, NSString *filter) {
    lastElements = [NSMutableArray array];
    visited = [NSHashTable hashTableWithOptions:NSPointerFunctionsObjectPointerPersonality];
    say(@"window %ld %.0fx%.0f \"%@\" (frames are x,y from the window's top left, in points)", (long)window.windowNumber,
        window.frame.size.width, window.frame.size.height, window.title ?: @"");
    dumpElement(window, 0, window, filter);
    visited = nil;
    say(@"%lu elements", (unsigned long)lastElements.count);
}

static id elementNumbered(NSString *argument) {
    NSString *digits = [argument hasPrefix:@"#"] ? [argument substringFromIndex:1] : argument;
    // integerValue reads anything that isn't a number as 0, which is an element.
    BOOL isNumber = digits.length && [digits rangeOfCharacterFromSet:NSCharacterSet.decimalDigitCharacterSet.invertedSet].location == NSNotFound;
    if (!isNumber) { say(@"\"%@\" is no element: give the #n of a tree line", argument); return nil; }
    NSInteger index = digits.integerValue;
    if (index >= (NSInteger)lastElements.count) { say(@"no element %@: run tree first", argument); return nil; }
    return lastElements[index];
}

static void dumpMenu(NSMenu *menu, int depth) {
    for (NSMenuItem *item in menu.itemArray) {
        if (item.isSeparatorItem) continue;
        NSString *shortcut = @"";
        if (item.keyEquivalent.length) {
            NSEventModifierFlags flags = item.keyEquivalentModifierMask;
            shortcut = [NSString stringWithFormat:@"  [%@%@%@%@%@]", (flags & NSEventModifierFlagControl) ? @"ctrl+" : @"",
                        (flags & NSEventModifierFlagOption) ? @"alt+" : @"", (flags & NSEventModifierFlagShift) ? @"shift+" : @"",
                        (flags & NSEventModifierFlagCommand) ? @"cmd+" : @"", item.keyEquivalent];
        }
        if (item.submenu) [item.submenu update];
        say(@"%*s%@%@%@%@", depth * 2, "", item.title, shortcut, item.isEnabled ? @"" : @" DISABLED", item.state == NSControlStateValueOn ? @" ✓" : @"");
        if (item.submenu) dumpMenu(item.submenu, depth + 1);
    }
}

static BOOL doMenu(NSMenu *menu, NSArray<NSString *> *path, NSUInteger at) {
    [menu update];
    for (NSMenuItem *item in menu.itemArray) {
        if (![item.title isEqualToString:path[at]]) continue;
        if (at == path.count - 1) {
            if (!item.isEnabled) { say(@"the item is disabled"); return YES; }
            [menu performActionForItemAtIndex:[menu indexOfItem:item]];
            say(@"done");
            return YES;
        }
        if (item.submenu) return doMenu(item.submenu, path, at + 1);
    }
    return NO;
}

// "Title > Item" as the titles to follow, one menu deep each.
static NSArray<NSString *> *menuPath(NSString *titles) {
    NSMutableArray<NSString *> *path = [NSMutableArray array];
    for (NSString *piece in [titles componentsSeparatedByString:@">"]) {
        [path addObject:[piece stringByTrimmingCharactersInSet:NSCharacterSet.whitespaceCharacterSet]];
    }
    return path;
}

// The window's own picture, which needs no Screen Recording permission, at 1 px per point (the nominal resolution
// option) so a frame of `tree` is the same rectangle in the picture. The SDK marks CGWindowListCreateImage as
// unavailable, hence the lookup by name.
static void shot(NSWindow *window, NSString *path) {
    typedef CGImageRef (*CreateImage)(CGRect, uint32_t, uint32_t, uint32_t);
    CreateImage createImage = (CreateImage)dlsym(RTLD_DEFAULT, "CGWindowListCreateImage");
    CGImageRef image = createImage ? createImage(CGRectNull, 1 << 3, (uint32_t)window.windowNumber, (1 << 0) | (1 << 4)) : NULL;
    if (!image) { say(@"no image"); return; }
    NSBitmapImageRep *bitmap = [[NSBitmapImageRep alloc] initWithCGImage:image];
    CGImageRelease(image);
    NSData *png = [bitmap representationUsingType:NSBitmapImageFileTypePNG properties:@{}];
    if (![png writeToFile:path atomically:YES]) { say(@"could not write %@", path); return; }
    say(@"%@ %ldx%ld", path, (long)bitmap.pixelsWide, (long)bitmap.pixelsHigh);
}

// Sends the action to the first object of the window that takes it: its responder chain from what has the focus,
// the window and its delegate, its view controllers, then the app. An action with no target would go to the window
// AppKit holds for key, which is not this one when the copy has several, and is none when it never came to the front.
static BOOL perform(SEL action, NSWindow *window) {
    NSMutableArray *candidates = [NSMutableArray array];
    for (NSResponder *responder = window.firstResponder; responder; responder = responder.nextResponder) [candidates addObject:responder];
    [candidates addObject:window];
    if (window.delegate) [candidates addObject:window.delegate];
    NSMutableArray<NSViewController *> *controllers = [NSMutableArray array];
    if (window.contentViewController) [controllers addObject:window.contentViewController];
    for (NSUInteger index = 0; index < controllers.count; index++) [controllers addObjectsFromArray:controllers[index].childViewControllers];
    [candidates addObjectsFromArray:controllers];
    [candidates addObject:NSApp];
    if (NSApp.delegate) [candidates addObject:NSApp.delegate];
    for (id candidate in candidates) {
        if ([candidate respondsToSelector:action]) return [NSApp sendAction:action to:candidate from:nil];
    }
    return NO;
}

static NSString *rest(NSArray<NSString *> *parts, NSUInteger from) {
    if (parts.count <= from) return @"";
    return [[parts subarrayWithRange:NSMakeRange(from, parts.count - from)] componentsJoinedByString:@" "];
}

static void run(NSString *line) {
    NSArray<NSString *> *parts = [line componentsSeparatedByString:@" "];
    NSString *name = parts[0];
    NSString *(^part)(NSUInteger) = ^NSString *(NSUInteger index) { return index < parts.count ? parts[index] : @""; };
    if ([name isEqualToString:@"wins"]) {
        listWindows();
    } else if ([name isEqualToString:@"tree"]) {
        tree(windowFor(part(1)), rest(parts, 2));
    } else if ([name isEqualToString:@"press"]) {
        id element = elementNumbered(part(1));
        if (!element) return;
        NSString *role = attribute(element, @selector(accessibilityRole));
        // Opening a menu doesn't return until the menu closes, so it is opened after this command has answered.
        // The driver's timers run while a menu tracks: `popup`, `pick` and `closepopup` still reach it.
        if ([role isEqualToString:NSAccessibilityMenuButtonRole] || [role isEqualToString:NSAccessibilityPopUpButtonRole]) {
            after(5, ^{ [element accessibilityPerformPress]; });
            say(@"opening its menu");
            return;
        }
        if ([element respondsToSelector:@selector(accessibilityPerformPress)] && [element accessibilityPerformPress]) say(@"pressed");
        else say(@"it has no press: click its frame instead");
    } else if ([name isEqualToString:@"showmenu"]) {
        id element = elementNumbered(part(1));
        if (!element) return;
        if (![element respondsToSelector:@selector(accessibilityPerformShowMenu)]) { say(@"it has no menu"); return; }
        after(5, ^{ [element accessibilityPerformShowMenu]; });
        say(@"asked");
    } else if ([name isEqualToString:@"reopen"]) {
        // What a click on the Dock icon sends: AppKit asks the delegate itself, with the windows as they are.
        NSAppleEventDescriptor *process = [NSAppleEventDescriptor currentProcessDescriptor];
        NSAppleEventDescriptor *event = [NSAppleEventDescriptor appleEventWithEventClass:'aevt' eventID:'rapp'
                                                                        targetDescriptor:process returnID:-1 transactionID:0];
        NSError *error = nil;
        [event sendEventWithOptions:NSAppleEventSendNoReply timeout:1 error:&error];
        if (error) say(@"reopen not sent: %@", error.localizedDescription);
        else say(@"reopen sent");
    } else if ([name isEqualToString:@"terminate"]) {
        after(200, ^{ [NSApp terminate:nil]; });
        say(@"terminating");
    } else if ([name isEqualToString:@"popup"]) {
        for (NSMenu *menu in tracked) dumpMenu(menu, 0);
        say(@"%ld menus open", (long)tracked.count);
    } else if ([name isEqualToString:@"closepopup"]) {
        for (NSMenu *menu in tracked.copy) [menu cancelTrackingWithoutAnimation];
    } else if ([name isEqualToString:@"pick"]) {
        NSMenu *menu = tracked.firstObject;
        if (!menu) { say(@"no menu open"); return; }
        if (!doMenu(menu, menuPath(rest(parts, 1)), 0)) say(@"no such item");
        [menu cancelTrackingWithoutAnimation];
    } else if ([name isEqualToString:@"focus"]) {
        id element = elementNumbered(part(1));
        if (!element) return;
        if ([element respondsToSelector:@selector(setAccessibilityFocused:)]) { [element setAccessibilityFocused:YES]; say(@"focused"); }
        else say(@"it takes no focus");
    } else if ([name isEqualToString:@"setvalue"]) {
        id element = elementNumbered(part(1));
        if (!element) return;
        if ([element respondsToSelector:@selector(setAccessibilityValue:)]) { [element setAccessibilityValue:rest(parts, 2)]; say(@"set"); }
        else say(@"it takes no value");
    } else if ([name isEqualToString:@"click"] || [name isEqualToString:@"doubleclick"] || [name isEqualToString:@"rightclick"]) {
        NSWindow *window = windowFor(part(1));
        click(window, part(2).doubleValue, part(3).doubleValue, [name isEqualToString:@"doubleclick"] ? 2 : 1, [name isEqualToString:@"rightclick"]);
        say(@"clicked window %ld", (long)window.windowNumber);
    } else if ([name isEqualToString:@"hover"]) {
        NSWindow *window = windowFor(part(1));
        sendMouse(window, NSEventTypeMouseMoved, NSMakePoint(part(2).doubleValue, window.frame.size.height - part(3).doubleValue), 0);
    } else if ([name isEqualToString:@"drag"]) {
        drag(windowFor(part(1)), part(2).doubleValue, part(3).doubleValue, part(4).doubleValue, part(5).doubleValue);
    } else if ([name isEqualToString:@"scroll"]) {
        scroll(windowFor(part(1)), part(2).doubleValue, part(3).doubleValue, part(4).intValue, part(5).intValue);
    } else if ([name isEqualToString:@"key"]) {
        key(windowFor(part(1)), part(2), rest(parts, 3));
    } else if ([name isEqualToString:@"postkey"]) {
        postKey(windowFor(part(1)), part(2), rest(parts, 3));
    } else if ([name isEqualToString:@"type"]) {
        NSWindow *window = windowFor(part(1));
        id responder = window.firstResponder;
        if ([responder respondsToSelector:@selector(insertText:replacementRange:)]) {
            [responder insertText:rest(parts, 2) replacementRange:NSMakeRange(NSNotFound, 0)];
            say(@"typed into %@", NSStringFromClass([responder class]));
        } else if ([responder respondsToSelector:@selector(insertText:)]) {
            [responder insertText:rest(parts, 2)];
            say(@"typed into %@", NSStringFromClass([responder class]));
        } else say(@"the first responder (%@) takes no text: click the field first", NSStringFromClass([responder class]));
    } else if ([name isEqualToString:@"responder"]) {
        say(@"%@", windowFor(part(1)).firstResponder);
    } else if ([name isEqualToString:@"resize"]) {
        NSWindow *window = windowFor(part(1));
        NSRect frame = window.frame;
        double top = NSMaxY(frame);
        // setFrame takes any size: a person's drag stops at the smallest one, and a layout under it is no bug.
        NSSize smallest = [window frameRectForContentRect:(NSRect){NSZeroPoint, window.contentMinSize}].size;
        smallest = NSMakeSize(MAX(smallest.width, window.minSize.width), MAX(smallest.height, window.minSize.height));
        frame.size = NSMakeSize(MAX(part(2).doubleValue, smallest.width), MAX(part(3).doubleValue, smallest.height));
        frame.origin.y = top - frame.size.height;
        [window setFrame:frame display:YES animate:NO];
        say(@"now %.0fx%.0f (min %.0fx%.0f)", window.frame.size.width, window.frame.size.height, window.minSize.width, window.minSize.height);
    } else if ([name isEqualToString:@"minsize"]) {
        NSWindow *window = windowFor(part(1));
        say(@"min %.0fx%.0f content min %.0fx%.0f", window.minSize.width, window.minSize.height, window.contentMinSize.width, window.contentMinSize.height);
    } else if ([name isEqualToString:@"togglesidebar"]) {
        // The sidebar is the main window's, whatever sheet is over it.
        NSWindow *window = windowFor(@"0");
        while (window.sheetParent) window = window.sheetParent;
        if (!perform(@selector(toggleSidebar:), window)) say(@"nothing in window %ld takes toggleSidebar", (long)window.windowNumber);
    } else if ([name isEqualToString:@"appearance"]) {
        NSApp.appearance = [part(1) isEqualToString:@"system"] ? nil
            : [NSAppearance appearanceNamed:[part(1) isEqualToString:@"dark"] ? NSAppearanceNameDarkAqua : NSAppearanceNameAqua];
        say(@"appearance %@", NSApp.effectiveAppearance.name);
    } else if ([name isEqualToString:@"escape"]) {
        NSWindow *window = windowFor(part(1));
        // A sheet's own view controller first: it is what closes a sheet, where a field in it would only take the
        // Escape for itself.
        id controller = window.contentViewController;
        if ([controller respondsToSelector:@selector(cancelOperation:)]) [controller cancelOperation:nil];
        else if (!perform(@selector(cancelOperation:), window)) say(@"nothing in window %ld takes Escape", (long)window.windowNumber);
    } else if ([name isEqualToString:@"menu"]) {
        [NSApp.mainMenu update];
        dumpMenu(NSApp.mainMenu, 0);
    } else if ([name isEqualToString:@"domenu"]) {
        if (!doMenu(NSApp.mainMenu, menuPath(rest(parts, 1)), 0)) say(@"no such menu item");
    } else if ([name isEqualToString:@"shot"]) {
        shot(windowFor(part(1)), rest(parts, 2));
    } else if ([name isEqualToString:@"axenable"]) {
        // Without this only AppKit's own views show in `tree`: SwiftUI builds its accessibility tree once an
        // assistive app has asked for the app's attributes, which these reads stand in for, and "enhanced user
        // interface" is the attribute VoiceOver sets.
        int error = 0;
        SEL selector = sel_getUid("_accessibilityValueForAttribute:clientError:");
        for (NSString *attributeName in @[@"AXChildren", @"AXWindows", @"AXFocusedUIElement", @"AXRole"]) {
            id value = ((id (*)(id, SEL, id, int *))objc_msgSend)(NSApp, selector, attributeName, &error);
            say(@"%@ -> %@ (%d)", attributeName, [value class], error);
        }
        // The attribute has no property in the newer accessibility API: only the older setter takes it.
#pragma clang diagnostic push
#pragma clang diagnostic ignored "-Wdeprecated-declarations"
        if ([part(1) isEqualToString:@"enhanced"]) [NSApp accessibilitySetValue:@YES forAttribute:@"AXEnhancedUserInterface"];
#pragma clang diagnostic pop
    } else if ([name isEqualToString:@"defaults"]) {
        NSUserDefaults *defaults = NSUserDefaults.standardUserDefaults;
        say(@"standard is the copy's own: %d", defaults == copyDefaults);
        for (NSString *key in [[defaults persistentDomainForName:copyDomain ?: NSBundle.mainBundle.bundleIdentifier] allKeys]) say(@"  %@", key);
    } else if ([name isEqualToString:@"audio"]) {
        for (AVPlayer *player in players) {
            say(@"player rate %.2f muted %d volume %.2f at %.0f s of %.0f s", player.rate, player.isMuted, player.volume,
                CMTimeGetSeconds(player.currentTime), CMTimeGetSeconds(player.currentItem.duration));
        }
        say(@"%lu players", (unsigned long)players.count);
    } else if ([name isEqualToString:@"notifications"]) {
        if (part(1).length) setNotificationPermission(part(1));
        listNotifications(^(NSString *line) { say(@"%@", line); });
    } else if ([name isEqualToString:@"notify"]) {
        notify(part(1), part(2), ^(NSString *line) { say(@"%@", line); });
    } else if ([name isEqualToString:@"closewindow"]) {
        [windowFor(part(1)) performClose:nil];
    } else if ([name isEqualToString:@"open"]) {
        [NSApp.delegate application:NSApp openURLs:@[[NSURL URLWithString:part(1)]]];
    } else {
        say(@"unknown command: %@", name);
    }
}

static void poll(void) {
    // The command is taken (renamed) before it runs, so one written while it runs is a new file, read on the next
    // turn: deleting `cmd` afterwards would delete that one unread, and hand its caller this command's answer.
    NSString *commandPath = [directory stringByAppendingPathComponent:@"cmd.running"];
    NSFileManager *files = NSFileManager.defaultManager;
    [files moveItemAtPath:[directory stringByAppendingPathComponent:@"cmd"] toPath:commandPath error:nil];
    NSString *commands = [NSString stringWithContentsOfFile:commandPath encoding:NSUTF8StringEncoding error:nil];
    if (commands) {
        output = [NSMutableString string];
        for (NSString *line in [commands componentsSeparatedByString:@"\n"]) {
            NSString *trimmed = [line stringByTrimmingCharactersInSet:NSCharacterSet.whitespaceCharacterSet];
            if (trimmed.length == 0) continue;
            @try { run(trimmed); } @catch (NSException *exception) { say(@"exception: %@", exception); }
        }
        [output writeToFile:[directory stringByAppendingPathComponent:@"out"] atomically:YES encoding:NSUTF8StringEncoding error:nil];
        [files removeItemAtPath:commandPath error:nil];
    }
    after(100, ^{ poll(); });
}

__attribute__((constructor)) static void start(void) {
    const char *path = getenv("DRIVER_DIR");
    if (!path) return;
    directory = [NSString stringWithUTF8String:path];
    // A command an earlier run of the copy died in the middle of is not run again.
    [NSFileManager.defaultManager removeItemAtPath:[directory stringByAppendingPathComponent:@"cmd.running"] error:nil];
    isolateDefaults();
    isolateNotifications();
    // The copy opens behind the other apps and is never brought to the front. A window that isn't key or main, in
    // an app that isn't active, drops the clicks and keys it is sent, and its controls draw and behave as inactive.
    method_setImplementation(class_getInstanceMethod([NSWindow class], @selector(isKeyWindow)), (IMP)yes);
    method_setImplementation(class_getInstanceMethod([NSWindow class], @selector(isMainWindow)), (IMP)yes);
    method_setImplementation(class_getInstanceMethod([NSApplication class], @selector(isActive)), (IMP)yes);
    // And it stays behind: the app brings itself to the front when it opens a link, which would take the focus
    // from whoever is at the Mac.
    method_setImplementation(class_getInstanceMethod([NSApplication class], @selector(activate)), (IMP)nothing);
    method_setImplementation(class_getInstanceMethod([NSApplication class], @selector(activateIgnoringOtherApps:)), (IMP)nothingForFlag);
    // A covered window stops drawing and animating, and the copy is usually under someone else's windows.
    method_setImplementation(class_getInstanceMethod([NSWindow class], @selector(occlusionState)), (IMP)visibleOcclusion);
    // The app's own occlusion too: a player stops drawing when another window covers the copy.
    method_setImplementation(class_getInstanceMethod([NSApplication class], @selector(occlusionState)), (IMP)visibleOcclusion);
    // The first click on a window that isn't in front only brings it forward: here it has to press what it lands on.
    class_replaceMethod([NSView class], @selector(acceptsFirstMouse:), (IMP)yesEvent, "c@:@");
    swap([AVPlayer class], @selector(play), (IMP)mutedPlay, (IMP *)&originalPlay);
    swap([AVPlayer class], @selector(setRate:), (IMP)mutedSetRate, (IMP *)&originalSetRate);
    swap([AVPlayer class], @selector(playImmediatelyAtRate:), (IMP)mutedPlayAtRate, (IMP *)&originalPlayAtRate);
    swap([AVPlayer class], @selector(setMuted:), (IMP)alwaysMuted, (IMP *)&originalSetMuted);
    swap([AVAudioPlayer class], @selector(play), (IMP)silentAudioPlay, (IMP *)&originalAudioPlay);
    swap([AVSpeechSynthesizer class], @selector(speakUtterance:), (IMP)silentSpeak, (IMP *)&originalSpeak);
    // The menus that are open, for `popup`, `pick` and `closepopup`: a menu is not in any window's tree.
    tracked = [NSMutableArray array];
    [NSNotificationCenter.defaultCenter addObserverForName:NSMenuDidBeginTrackingNotification object:nil queue:nil usingBlock:^(NSNotification *n) { [tracked addObject:n.object]; }];
    [NSNotificationCenter.defaultCenter addObserverForName:NSMenuDidEndTrackingNotification object:nil queue:nil usingBlock:^(NSNotification *n) { [tracked removeObject:n.object]; }];
    after(100, ^{ poll(); });
}
