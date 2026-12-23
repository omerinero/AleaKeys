#import "AleaKeyboardView.h"
#import "AleaKeyboardHost.h"

#import <React/RCTAssert.h>
#import <React/RCTUtils.h>
#import <react/renderer/components/AleaKeysSpec/ComponentDescriptors.h>
#import <react/renderer/components/AleaKeysSpec/EventEmitters.h>
#import <react/renderer/components/AleaKeysSpec/Props.h>
#import <react/renderer/components/AleaKeysSpec/RCTComponentViewHelpers.h>
#import <react/utils/FollyConvert.h>

using namespace facebook::react;

@interface AleaKeyboardView () <RCTAleaKeyboardViewViewProtocol, AleaKeyboardHostDelegate>
@end

@implementation AleaKeyboardView {
  AleaKeyboardHost *_host;
}

+ (ComponentDescriptorProvider)componentDescriptorProvider
{
  return concreteComponentDescriptorProvider<AleaKeyboardViewComponentDescriptor>();
}

/// A view that is not reused cannot keep anything of the previous input.
+ (BOOL)shouldBeRecycled
{
  return NO;
}

- (instancetype)initWithFrame:(CGRect)frame
{
  if (self = [super initWithFrame:frame]) {
    _props = AleaKeyboardViewShadowNode::defaultSharedProps();
    _host = [AleaKeyboardHost new];
    _host.delegate = self;
    self.contentView = _host;
  }
  return self;
}

- (void)updateProps:(const Props::Shared &)props oldProps:(const Props::Shared &)oldProps
{
  const auto &options = static_cast<const AleaKeyboardViewProps &>(*props).options;
  if (options != static_cast<const AleaKeyboardViewProps &>(*_props).options) {
    NSString *error = [_host startWithOptions:convertFollyDynamicToId(options)];
    if (error) {
      RCTFatal(RCTErrorWithMessage(error));
    }
  }
  [super updateProps:props oldProps:oldProps];
}

/// React Native sets the direction only on this view, and its subviews do not inherit it.
- (void)updateLayoutMetrics:(const LayoutMetrics &)layoutMetrics
           oldLayoutMetrics:(const LayoutMetrics &)oldLayoutMetrics
{
  [super updateLayoutMetrics:layoutMetrics oldLayoutMetrics:oldLayoutMetrics];
  _host.traitOverrides.layoutDirection = layoutMetrics.layoutDirection == LayoutDirection::RightToLeft
      ? UITraitEnvironmentLayoutDirectionRightToLeft
      : UITraitEnvironmentLayoutDirectionLeftToRight;
}

- (void)handleCommand:(const NSString *)commandName args:(const NSArray *)args
{
  RCTAleaKeyboardViewHandleCommand(self, commandName, args);
}

- (void)reshuffle
{
  [_host reshuffle];
}

- (void)setActive:(BOOL)active
{
  [_host setActive:active];
}

#pragma mark - AleaKeyboardHostDelegate

- (void)keyboardDidSubmit:(const uint8_t *)bytes count:(NSInteger)count
{
  if (auto emitter = [self emitter]) {
    emitter->onSubmitBytes({.bytes = std::vector<int>(bytes, bytes + count)});
  }
}

- (void)keyboardDidSend:(AleaKeyboardHostEvent)event length:(NSInteger)length
{
  using Type = AleaKeyboardViewEventEmitter::OnKeyboardEventType;
  Type type;
  switch (event) {
    case AleaKeyboardHostEventInputChanged:
      type = Type::InputChanged;
      break;
    case AleaKeyboardHostEventReshuffled:
      type = Type::Reshuffled;
      break;
    case AleaKeyboardHostEventConfirmed:
      type = Type::Confirmed;
      break;
    case AleaKeyboardHostEventSendRequested:
      type = Type::SendRequested;
      break;
  }
  if (auto emitter = [self emitter]) {
    emitter->onKeyboardEvent({.type = type, .length = static_cast<int>(length)});
  }
}

- (void)keyboardIsReady
{
  if (auto emitter = [self emitter]) {
    emitter->onViewReady({});
  }
}

- (void)keyboardNeedsHeight:(CGFloat)height
{
  if (auto emitter = [self emitter]) {
    emitter->onHeightChange({.height = height});
  }
}

/// Null before the view is mounted and after it is removed.
- (std::shared_ptr<const AleaKeyboardViewEventEmitter>)emitter
{
  return std::static_pointer_cast<const AleaKeyboardViewEventEmitter>(_eventEmitter);
}

@end
