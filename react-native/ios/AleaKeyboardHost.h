#import <UIKit/UIKit.h>

// The Objective-C interface of `Host/AleaKeyboardHost.swift`. The header that Swift generates cannot be
// imported from Objective-C++ in a Swift package. Change both files together.

NS_ASSUME_NONNULL_BEGIN

typedef NS_ENUM(NSInteger, AleaKeyboardHostEvent) {
  AleaKeyboardHostEventInputChanged,
  AleaKeyboardHostEventReshuffled,
  AleaKeyboardHostEventConfirmed,
  AleaKeyboardHostEventSendRequested,
};

@protocol AleaKeyboardHostDelegate <NSObject>
- (void)keyboardDidSubmit:(const uint8_t *)bytes count:(NSInteger)count;
- (void)keyboardDidSend:(AleaKeyboardHostEvent)event length:(NSInteger)length;
- (void)keyboardIsReady;
- (void)keyboardNeedsHeight:(CGFloat)height;
@end

@interface AleaKeyboardHost : UIView
@property (nonatomic, weak, nullable) id<AleaKeyboardHostDelegate> delegate;
- (nullable NSString *)startWithOptions:(nullable id)options;
- (void)setActive:(BOOL)active;
- (void)reshuffle;
@end

NS_ASSUME_NONNULL_END
