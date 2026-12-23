package blackbox.mixin;
import blackbox.BB;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
@Mixin(targets="net.minecraft.client.Minecraft", remap=false)
abstract class Game {
    @Inject(method="method_2106()V", at=@At("HEAD"), require=0)
    private void bb$enter0(CallbackInfo ci) { BB.enter(2); }
    @Inject(method="method_2106()V", at=@At("RETURN"), require=0)
    private void bb$leave0(CallbackInfo ci) { BB.leave(2); }
    @Inject(method="method_2137()V", at=@At("HEAD"), require=0)
    private void bb$enter1(CallbackInfo ci) { BB.enter(3); }
    @Inject(method="method_2137()V", at=@At("RETURN"), require=0)
    private void bb$leave1(CallbackInfo ci) { BB.leave(3); }
    @Inject(method="method_2115(Lnet/minecraft/class_18;Ljava/lang/String;Lnet/minecraft/class_54;)V", at=@At("HEAD"), require=0)
    private void bb$enter2(CallbackInfo ci) { BB.enter(5); }
    @Inject(method="method_2115(Lnet/minecraft/class_18;Ljava/lang/String;Lnet/minecraft/class_54;)V", at=@At("RETURN"), require=0)
    private void bb$leave2(CallbackInfo ci) { BB.leave(5); }
    @Inject(method="method_2105()V", at=@At("HEAD"), require=0)
    private void bb$enter3(CallbackInfo ci) { BB.enter(13); }
    @Inject(method="method_2105()V", at=@At("RETURN"), require=0)
    private void bb$leave3(CallbackInfo ci) { BB.leave(13); }
    @Inject(method="method_2129()V", at=@At("HEAD"), require=0)
    private void bb$enter4(CallbackInfo ci) { BB.enter(14); }
    @Inject(method="method_2129()V", at=@At("RETURN"), require=0)
    private void bb$leave4(CallbackInfo ci) { BB.leave(14); }
    @Inject(method="run()V",at=@At("HEAD")) private void bb$run(CallbackInfo ci){BB.gameStart();}
    @Inject(method="run()V",at=@At("RETURN")) private void bb$return(CallbackInfo ci){BB.gameReturn();}
    // Vanilla exits the JVM before Minecraft.run() can return. Only ordinal 0 is
    // normal cleanup; ordinal 1 is the exception-table finally path and is not clean.
    @Inject(method="method_2129()V",at=@At(value="INVOKE",target="Ljava/lang/System;exit(I)V",ordinal=0),require=0)
    private void bb$orderlyExit(CallbackInfo ci){BB.orderly();}
    @Inject(method="method_2132()V",at=@At("HEAD"),require=0)
    private void bb$requestExit(CallbackInfo ci){BB.requestStop();}
    @Inject(method="method_2129()V",at=@At(value="INVOKE",target="Ljava/lang/System;exit(I)V",ordinal=1),require=0)
    private void bb$exceptionExit(CallbackInfo ci){BB.exceptionalCleanup();}
    @Inject(method="method_2126(Lnet/minecraft/class_447;)V",at=@At("HEAD"))
    private void bb$report(net.minecraft.class_447 report,CallbackInfo ci){if(report!=null)BB.capture(true,report.field_1705);}
}
