#import <Foundation/Foundation.h>

// Gives the copy a notification center of its own, so nothing it plans reaches the system (see notifications.m).
void isolateNotifications(void);
void listNotifications(void (^say)(NSString *line));
// `answer` is granted, denied or ask, which leaves it for the app to ask; any other word changes nothing.
void setNotificationPermission(NSString *answer);
// Shows a planned notification, and with an action presses it: `open`, or the id of one of its buttons.
void notify(NSString *identifier, NSString *action, void (^say)(NSString *line));
