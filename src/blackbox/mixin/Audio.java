package blackbox.mixin;
import blackbox.BB;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(targets="net.minecraft.class_617", remap=false)
abstract class Audio {
    @Inject(method="method_2017()V", at=@At("HEAD"), require=0)
    private void bb$enter0(CallbackInfo ci) { BB.enter(12); }
    @Inject(method="method_2017()V", at=@At("RETURN"), require=0)
    private void bb$leave0(CallbackInfo ci) { BB.leave(12); }
    @Inject(method="method_2013(Lnet/minecraft/class_127;F)V", at=@At("HEAD"), require=0)
    private void bb$enter1(CallbackInfo ci) { BB.enter(12); }
    @Inject(method="method_2013(Lnet/minecraft/class_127;F)V", at=@At("RETURN"), require=0)
    private void bb$leave1(CallbackInfo ci) { BB.leave(12); }
    @Inject(method="method_2019()V", at=@At("HEAD"), require=0)
    private void bb$enter2(CallbackInfo ci) { BB.enter(12); }
    @Inject(method="method_2019()V", at=@At("RETURN"), require=0)
    private void bb$leave2(CallbackInfo ci) { BB.leave(12); }
}
