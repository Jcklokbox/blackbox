package blackbox.mixin;
import blackbox.BB;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(targets="net.minecraft.class_555", remap=false)
abstract class Frame {
    @Inject(method="method_1844(F)V", at=@At("HEAD"), require=0)
    private void bb$enter0(CallbackInfo ci) { BB.enter(7); }
    @Inject(method="method_1844(F)V", at=@At("RETURN"), require=0)
    private void bb$leave0(CallbackInfo ci) { BB.leave(7); }
    @Inject(method="method_1840(FI)V", at=@At("HEAD"), require=0)
    private void bb$enter1(CallbackInfo ci) { BB.enter(8); }
    @Inject(method="method_1840(FI)V", at=@At("RETURN"), require=0)
    private void bb$leave1(CallbackInfo ci) { BB.leave(8); }
    @Inject(method="method_1846()V", at=@At("HEAD"), require=0)
    private void bb$enter2(CallbackInfo ci) { BB.enter(9); }
    @Inject(method="method_1846()V", at=@At("RETURN"), require=0)
    private void bb$leave2(CallbackInfo ci) { BB.leave(9); }
    @Inject(method="method_1847(F)V", at=@At("HEAD"), require=0)
    private void bb$enter3(CallbackInfo ci) { BB.enter(10); }
    @Inject(method="method_1847(F)V", at=@At("RETURN"), require=0)
    private void bb$leave3(CallbackInfo ci) { BB.leave(10); }
    @Inject(method="method_1845(FI)V", at=@At("HEAD"), require=0)
    private void bb$enter4(CallbackInfo ci) { BB.enter(11); }
    @Inject(method="method_1845(FI)V", at=@At("RETURN"), require=0)
    private void bb$leave4(CallbackInfo ci) { BB.leave(11); }
}
