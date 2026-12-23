package blackbox.mixin;
import blackbox.BB;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Pseudo
@Mixin(targets="io.github.jcklokbox.weather.WeatherRenderer", remap=false)
abstract class Weather {
    @Inject(method="draw(Lnet/minecraft/client/Minecraft;Lnet/minecraft/class_18;IFF)V", at=@At("HEAD"), require=0)
    private void bb$enter0(CallbackInfo ci) { BB.enter(17); }
    @Inject(method="draw(Lnet/minecraft/client/Minecraft;Lnet/minecraft/class_18;IFF)V", at=@At("RETURN"), require=0)
    private void bb$leave0(CallbackInfo ci) { BB.leave(17); }
}
