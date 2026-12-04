param([string]$Destino)
$inv = [Globalization.CultureInfo]::InvariantCulture
$utf8 = New-Object Text.UTF8Encoding $false
function N($n) { ([double]$n).ToString("0.##", $inv) }
function Circulo($cx, $cy, $r) { "M$(N ($cx-$r)),$(N $cy) a$(N $r),$(N $r) 0 1 0 $(N (2*$r)),0 a$(N $r),$(N $r) 0 1 0 $(N (-2*$r)),0 z" }
function Flor($cx, $cy, $s) {
    $p = ""
    for ($k = 0; $k -lt 5; $k++) {
        $a = (-90 + $k * 72) * [Math]::PI / 180
        $p += Circulo ($cx + [Math]::Cos($a) * $s * 0.55) ($cy + [Math]::Sin($a) * $s * 0.55) ($s * 0.48)
    }
    "        <path android:pathData=`"$p`" android:fillColor=`"#F4C2CF`" />`n        <path android:pathData=`"$(Circulo $cx $cy ($s * 0.2))`" android:fillColor=`"#D9667F`" />`n"
}

$petalos = @(
    @{ x = 84;  y = 60; t = 8; dur = 4200; ret = 0;    dx = 34; dy = 80 },
    @{ x = 108; y = 28; t = 7; dur = 5200; ret = 900;  dx = 46; dy = 100 },
    @{ x = 130; y = 34; t = 7; dur = 4600; ret = 2100; dx = 30; dy = 94 },
    @{ x = 76;  y = 88; t = 6; dur = 3800; ret = 1500; dx = 26; dy = 54 },
    @{ x = 54;  y = 62; t = 6; dur = 5600; ret = 3000; dx = 40; dy = 80 }
)

$v = "<?xml version=`"1.0`" encoding=`"utf-8`"?>`n<vector xmlns:android=`"http://schemas.android.com/apk/res/android`"`n    android:width=`"180dp`"`n    android:height=`"150dp`"`n    android:viewportWidth=`"180`"`n    android:viewportHeight=`"150`">`n"
$v += "    <group android:name=`"rama`" android:pivotX=`"0`" android:pivotY=`"58`">`n"
$v += "        <path android:pathData=`"M0,58 C24,52 50,64 80,56 C100,50 116,38 130,30 M50,58 C56,70 62,78 74,84 M96,50 C104,42 108,34 106,22`" android:strokeColor=`"#5A3E36`" android:strokeWidth=`"3.5`" android:strokeLineCap=`"round`" android:strokeLineJoin=`"round`" />`n"
foreach ($fl in @(@(80,56,10), @(74,84,9), @(106,22,8), @(130,30,9), @(30,55,8), @(116,44,6))) { $v += Flor $fl[0] $fl[1] $fl[2] }
$v += "    </group>`n"
$i = 0
foreach ($p in $petalos) {
    $t = $p.t
    $hoja = "M$(N (-$t/2)),0 Q0,$(N ($t*0.45)) $(N ($t/2)),0 Q0,$(N (-$t*0.45)) $(N (-$t/2)),0 z"
    $v += "    <group android:name=`"petalo$i`" android:translateX=`"$($p.x)`" android:translateY=`"$($p.y)`">`n"
    $v += "        <group android:name=`"giro$i`">`n"
    $v += "            <path android:name=`"hoja$i`" android:pathData=`"$hoja`" android:fillColor=`"#F4C2CF`" android:fillAlpha=`"0`" />`n"
    $v += "        </group>`n    </group>`n"
    $i++
}
$v += "</vector>`n"
[IO.File]::WriteAllText((Join-Path $Destino "ilus_sakura.xml"), $v, $utf8)

$a = "<?xml version=`"1.0`" encoding=`"utf-8`"?>`n<animated-vector xmlns:android=`"http://schemas.android.com/apk/res/android`"`n    xmlns:aapt=`"http://schemas.android.com/aapt`"`n    android:drawable=`"@drawable/ilus_sakura`">`n"
$a += @"
    <target android:name="rama">
        <aapt:attr name="android:animation">
            <objectAnimator
                android:duration="2800"
                android:interpolator="@android:interpolator/accelerate_decelerate"
                android:propertyName="rotation"
                android:repeatCount="infinite"
                android:repeatMode="reverse"
                android:valueFrom="-2.5"
                android:valueTo="2.5"
                android:valueType="floatType" />
        </aapt:attr>
    </target>

"@
function Anim($prop, $desde, $hasta, $dur, $ret, $interp = "@android:interpolator/linear") {
    "                <objectAnimator android:propertyName=`"$prop`" android:valueFrom=`"$(N $desde)`" android:valueTo=`"$(N $hasta)`" android:valueType=`"floatType`" android:duration=`"$dur`" android:startOffset=`"$ret`" android:repeatCount=`"infinite`" android:repeatMode=`"restart`" android:interpolator=`"$interp`" />`n"
}
$i = 0
foreach ($p in $petalos) {
    $a += "    <target android:name=`"petalo$i`">`n        <aapt:attr name=`"android:animation`">`n            <set>`n"
    $a += Anim "translateX" $p.x ($p.x + $p.dx) $p.dur $p.ret "@android:interpolator/decelerate_quad"
    $a += Anim "translateY" $p.y ($p.y + $p.dy) $p.dur $p.ret "@android:interpolator/accelerate_quad"
    $a += "            </set>`n        </aapt:attr>`n    </target>`n"
    $a += "    <target android:name=`"giro$i`">`n        <aapt:attr name=`"android:animation`">`n"
    $a += (Anim "rotation" 0 (300 + 60 * $i) $p.dur $p.ret).Replace("                <", "            <")
    $a += "        </aapt:attr>`n    </target>`n"
    $a += "    <target android:name=`"hoja$i`">`n        <aapt:attr name=`"android:animation`">`n"
    $a += "            <objectAnimator android:duration=`"$($p.dur)`" android:startOffset=`"$($p.ret)`" android:repeatCount=`"infinite`" android:repeatMode=`"restart`">`n"
    $a += "                <propertyValuesHolder android:propertyName=`"fillAlpha`" android:valueType=`"floatType`">`n"
    $a += "                    <keyframe android:fraction=`"0`" android:value=`"0`" />`n                    <keyframe android:fraction=`"0.12`" android:value=`"0.95`" />`n                    <keyframe android:fraction=`"0.7`" android:value=`"0.9`" />`n                    <keyframe android:fraction=`"1`" android:value=`"0`" />`n"
    $a += "                </propertyValuesHolder>`n            </objectAnimator>`n        </aapt:attr>`n    </target>`n"
    $i++
}
$a += "</animated-vector>`n"
[IO.File]::WriteAllText((Join-Path $Destino "ilus_sakura_animada.xml"), $a, $utf8)
"ok"
