package blackbox.mixin;
import blackbox.BB;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(targets="net.minecraft.class_18", remap=false)
abstract class WorldPhase {
    @Inject(method="method_242()V", at=@At("HEAD"), require=0)
    private void bb$enter0(CallbackInfo ci) { BB.enter(4); }
    @Inject(method="method_242()V", at=@At("RETURN"), require=0)
    private void bb$leave0(CallbackInfo ci) { BB.leave(4); }
    @Inject(method="method_271()V", at=@At("HEAD"), require=0)
    private void bb$enter1(CallbackInfo ci) { BB.enter(6); }
    @Inject(method="method_271()V", at=@At("RETURN"), require=0)
    private void bb$leave1(CallbackInfo ci) { BB.leave(6); }
}
