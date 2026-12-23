package blackbox.mixin;
import blackbox.BB;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Pseudo
@Mixin(targets="net.sergey.memento.client.CaptureSession", remap=false)
abstract class MementoCapture {
    @Inject(method="recordTick(Lnet/minecraft/client/Minecraft;)V", at=@At("HEAD"), require=0)
    private void bb$enter0(CallbackInfo ci) { BB.enter(15); }
    @Inject(method="recordTick(Lnet/minecraft/client/Minecraft;)V", at=@At("RETURN"), require=0)
    private void bb$leave0(CallbackInfo ci) { BB.leave(15); }
}
