"""Generate explicit tiny Babric intermediary mixins, no mapping plugin required."""
import json
from pathlib import Path
root=Path(__file__).parent
phases={'Game':('net.minecraft.client.Minecraft',[(2,'method_2106()V'),(3,'method_2137()V'),(5,'method_2115(Lnet/minecraft/class_18;Ljava/lang/String;Lnet/minecraft/class_54;)V'),(13,'method_2105()V'),(14,'method_2129()V')]),
'Frame':('net.minecraft.class_555',[(7,'method_1844(F)V'),(8,'method_1840(FI)V'),(9,'method_1846()V'),(10,'method_1847(F)V'),(11,'method_1845(FI)V')]),
'WorldPhase':('net.minecraft.class_18',[(4,'method_242()V'),(6,'method_271()V')]),
'Audio':('net.minecraft.class_617',[(12,'method_2017()V'),(12,'method_2013(Lnet/minecraft/class_127;F)V'),(12,'method_2019()V')]),
'MementoCapture':('net.sergey.memento.client.CaptureSession',[(15,'recordTick(Lnet/minecraft/client/Minecraft;)V')]),
'MementoReplay':('net.sergey.memento.client.memory.MemorySceneRenderer',[(16,'render(D)V')]),
'Weather':('io.github.jcklokbox.weather.WeatherRenderer',[(17,'draw(Lnet/minecraft/client/Minecraft;Lnet/minecraft/class_18;IFF)V')])}
for name,(target,methods) in phases.items():
 optional=name.startswith('Memento') or name=='Weather'
 t='package blackbox.mixin;\nimport blackbox.BB;\nimport org.spongepowered.asm.mixin.*;\nimport org.spongepowered.asm.mixin.injection.*;\nimport org.spongepowered.asm.mixin.injection.callback.CallbackInfo;\n'
 if optional:t+='@Pseudo\n'
 t+='@Mixin(targets="'+target+'", remap=false)\nabstract class '+name+' {\n'
 for idx,(code,method) in enumerate(methods):
  for edge,action in [('HEAD','enter'),('RETURN','leave')]:
   t+=f'    @Inject(method="{method}", at=@At("{edge}"), require=0)\n    private void bb${action}{idx}(CallbackInfo ci) {{ BB.{action}({code}); }}\n'
 if name=='Game':
  t+='''    @Inject(method="run()V",at=@At("HEAD")) private void bb$run(CallbackInfo ci){BB.gameStart();}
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
'''
 (root/'src/blackbox/mixin'/f'{name}.java').write_text(t+'}\n')
(root/'resources/babric-blackbox.mixins.json').write_text(json.dumps(dict(required=False,minVersion="0.8",package="blackbox.mixin",compatibilityLevel="JAVA_17",client=list(phases),injectors=dict(defaultRequire=0)),indent=2)+'\n')
