#import "notifications.h"
#import <AppKit/AppKit.h>
#import <UserNotifications/UserNotifications.h>
#import <objc/runtime.h>

// A notification center of the copy's own. macOS keeps one for each bundle id, and the copies have the installed
// app's: one that plans its reminders, or finds them off, would take away the ones the person is waiting for, and
// asking for the permission would put macOS's prompt in front of whoever is at the Mac. So nothing reaches the
// system: what the app plans is kept in the copy's preferences, as the system keeps it between launches, and nothing
// shows by itself: `notify` shows one and presses it.

@interface UNNotification (Private)
+ (instancetype)notificationWithRequest:(UNNotificationRequest *)request date:(NSDate *)date;
@end

@interface UNNotificationResponse (Private)
+ (instancetype)responseWithNotification:(UNNotification *)notification actionIdentifier:(NSString *)actionIdentifier;
@end

static NSString *const pendingKey = @"DriverPendingNotifications";
static NSString *const shownKey = @"DriverShownNotifications";
static NSString *const permissionKey = @"DriverNotificationPermission";
static NSSet<UNNotificationCategory *> *categories;

// What is kept is a dictionary of requests by id, as the system replaces one that comes with an id it has.
static NSMutableDictionary<NSString *, UNNotificationRequest *> *load(NSString *key) {
    NSData *data = [NSUserDefaults.standardUserDefaults dataForKey:key];
    if (!data) return [NSMutableDictionary dictionary];
    NSSet *classes = [NSSet setWithObjects:NSDictionary.class, NSString.class, UNNotificationRequest.class, nil];
    NSDictionary *kept = [NSKeyedUnarchiver unarchivedObjectOfClasses:classes fromData:data error:nil];
    return kept.mutableCopy ?: [NSMutableDictionary dictionary];
}

static void save(NSString *key, NSDictionary *requests) {
    NSData *data = [NSKeyedArchiver archivedDataWithRootObject:requests requiringSecureCoding:YES error:nil];
    [NSUserDefaults.standardUserDefaults setObject:data forKey:key];
}

// The app adds dozens at once from several threads.
static void change(NSString *key, void (^block)(NSMutableDictionary<NSString *, UNNotificationRequest *> *)) {
    @synchronized(pendingKey) {
        NSMutableDictionary *requests = load(key);
        block(requests);
        save(key, requests);
    }
}

// The system answers on a queue of its own, never before the call returns.
static void answer(dispatch_block_t block) { dispatch_async(dispatch_get_global_queue(QOS_CLASS_DEFAULT, 0), block); }

static UNAuthorizationStatus permission(void) {
    return [NSUserDefaults.standardUserDefaults integerForKey:permissionKey];
}

static UNAuthorizationStatus copyAuthorizationStatus(id self, SEL _cmd) { return permission(); }

static void copyRequestAuthorization(id self, SEL _cmd, UNAuthorizationOptions options, void (^completion)(BOOL, NSError *)) {
    if (permission() == UNAuthorizationStatusNotDetermined) {
        [NSUserDefaults.standardUserDefaults setInteger:UNAuthorizationStatusAuthorized forKey:permissionKey];
    }
    answer(^{ completion(permission() == UNAuthorizationStatusAuthorized, nil); });
}

static void copyAdd(id self, SEL _cmd, UNNotificationRequest *request, void (^completion)(NSError *)) {
    // With no trigger it shows at once.
    change(request.trigger ? pendingKey : shownKey, ^(NSMutableDictionary *requests) { requests[request.identifier] = request; });
    if (completion) answer(^{ completion(nil); });
}

static void copyGetPending(id self, SEL _cmd, void (^completion)(NSArray *)) {
    NSArray *requests = load(pendingKey).allValues;
    answer(^{ completion(requests); });
}

static void copyGetShown(id self, SEL _cmd, void (^completion)(NSArray *)) {
    NSMutableArray *notifications = [NSMutableArray array];
    for (UNNotificationRequest *request in load(shownKey).allValues) {
        [notifications addObject:[UNNotification notificationWithRequest:request date:NSDate.date]];
    }
    answer(^{ completion(notifications); });
}

static void copyRemovePending(id self, SEL _cmd, NSArray<NSString *> *ids) {
    change(pendingKey, ^(NSMutableDictionary *requests) { [requests removeObjectsForKeys:ids]; });
}

static void copyRemoveShown(id self, SEL _cmd, NSArray<NSString *> *ids) {
    change(shownKey, ^(NSMutableDictionary *requests) { [requests removeObjectsForKeys:ids]; });
}

// The app sets them from a thread of its own, and `notifications` reads them on the main one.
static void copySetCategories(id self, SEL _cmd, NSSet *newCategories) {
    @synchronized(shownKey) { categories = newCategories; }
}

static void replace(Class class, SEL selector, IMP replacement) {
    method_setImplementation(class_getInstanceMethod(class, selector), replacement);
}

void isolateNotifications(void) {
    Class center = UNUserNotificationCenter.class;
    replace(UNNotificationSettings.class, @selector(authorizationStatus), (IMP)copyAuthorizationStatus);
    replace(center, @selector(requestAuthorizationWithOptions:completionHandler:), (IMP)copyRequestAuthorization);
    replace(center, @selector(addNotificationRequest:withCompletionHandler:), (IMP)copyAdd);
    replace(center, @selector(getPendingNotificationRequestsWithCompletionHandler:), (IMP)copyGetPending);
    replace(center, @selector(getDeliveredNotificationsWithCompletionHandler:), (IMP)copyGetShown);
    replace(center, @selector(removePendingNotificationRequestsWithIdentifiers:), (IMP)copyRemovePending);
    replace(center, @selector(removeDeliveredNotificationsWithIdentifiers:), (IMP)copyRemoveShown);
    replace(center, @selector(setNotificationCategories:), (IMP)copySetCategories);
}

static NSDate *dateOf(UNNotificationRequest *request) {
    UNNotificationTrigger *trigger = request.trigger;
    if ([trigger isKindOfClass:UNCalendarNotificationTrigger.class]) return [(UNCalendarNotificationTrigger *)trigger nextTriggerDate];
    if ([trigger isKindOfClass:UNTimeIntervalNotificationTrigger.class]) return [(UNTimeIntervalNotificationTrigger *)trigger nextTriggerDate];
    return nil;
}

static void list(NSString *title, NSString *key, void (^say)(NSString *)) {
    NSArray<UNNotificationRequest *> *requests = [load(key).allValues sortedArrayUsingComparator:^(UNNotificationRequest *a, UNNotificationRequest *b) {
        return [a.identifier compare:b.identifier];
    }];
    say([NSString stringWithFormat:@"%lu %@", (unsigned long)requests.count, title]);
    for (UNNotificationRequest *request in requests) {
        NSString *date = [NSDateFormatter localizedStringFromDate:dateOf(request) ?: NSDate.date dateStyle:NSDateFormatterShortStyle timeStyle:NSDateFormatterShortStyle];
        say([NSString stringWithFormat:@"  %@ at %@: \"%@\" \"%@\"", request.identifier, date, request.content.title,
            [request.content.body stringByReplacingOccurrencesOfString:@"\n" withString:@" / "]]);
    }
}

void listNotifications(void (^say)(NSString *)) {
    say([NSString stringWithFormat:@"permission %@", @[@"not asked", @"denied", @"granted"][MIN(permission(), 2)]]);
    NSSet<UNNotificationCategory *> *current;
    @synchronized(shownKey) { current = categories; }
    for (UNNotificationCategory *category in current) {
        NSMutableArray *actions = [NSMutableArray array];
        for (UNNotificationAction *action in category.actions) [actions addObject:[NSString stringWithFormat:@"%@ \"%@\"", action.identifier, action.title]];
        say([NSString stringWithFormat:@"%@: %@", category.identifier, [actions componentsJoinedByString:@", "]]);
    }
    list(@"planned", pendingKey, say);
    list(@"shown", shownKey, say);
}

void setNotificationPermission(NSString *answer) {
    NSDictionary<NSString *, NSNumber *> *statuses = @{
        @"granted": @(UNAuthorizationStatusAuthorized),
        @"denied": @(UNAuthorizationStatusDenied),
        @"ask": @(UNAuthorizationStatusNotDetermined),
    };
    // A mistyped word leaves the permission as it was, which `notifications` prints next.
    NSNumber *status = statuses[answer];
    if (status) [NSUserDefaults.standardUserDefaults setInteger:status.integerValue forKey:permissionKey];
}

void notify(NSString *identifier, NSString *action, void (^say)(NSString *)) {
    UNNotificationRequest *request = load(pendingKey)[identifier] ?: load(shownKey)[identifier];
    if (!request) { say(@"no such notification (see notifications)"); return; }
    UNUserNotificationCenter *center = UNUserNotificationCenter.currentNotificationCenter;
    UNNotification *notification = [UNNotification notificationWithRequest:request date:NSDate.date];
    copyRemovePending(nil, nil, @[identifier]);
    if (action.length == 0) {
        change(shownKey, ^(NSMutableDictionary *requests) { requests[identifier] = request; });
        say(@"shown");
        return;
    }
    // The system takes a notification away as soon as it is pressed.
    copyRemoveShown(nil, nil, @[identifier]);
    NSString *pressed = [action isEqualToString:@"open"] ? UNNotificationDefaultActionIdentifier : action;
    UNNotificationResponse *response = [UNNotificationResponse responseWithNotification:notification actionIdentifier:pressed];
    [center.delegate userNotificationCenter:center didReceiveNotificationResponse:response withCompletionHandler:^{}];
    say([NSString stringWithFormat:@"pressed %@", pressed]);
}
