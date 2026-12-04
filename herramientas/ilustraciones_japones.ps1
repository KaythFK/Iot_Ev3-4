param([string]$Destino)
$inv = [Globalization.CultureInfo]::InvariantCulture
$utf8 = New-Object Text.UTF8Encoding $false
function N($n) { ([double]$n).ToString("0.##", $inv) }
function Circulo($cx, $cy, $r) { "M$(N ($cx-$r)),$(N $cy) a$(N $r),$(N $r) 0 1 0 $(N (2*$r)),0 a$(N $r),$(N $r) 0 1 0 $(N (-2*$r)),0 z" }
function Ruta($datos, $relleno, $trazo = $null, $ancho = 0, $alfa = 1) {
    $s = "    <path android:pathData=`"$datos`""
    if ($relleno) { $s += " android:fillColor=`"$relleno`"" }
    if ($alfa -ne 1) { $s += " android:fillAlpha=`"$(N $alfa)`"" }
    if ($trazo) { $s += " android:strokeColor=`"$trazo`" android:strokeWidth=`"$(N $ancho)`" android:strokeLineCap=`"round`" android:strokeLineJoin=`"round`"" }
    $s + " />`n"
}
function Flor($cx, $cy, $s, $color = "#F4C2CF") {
    $p = ""
    for ($k = 0; $k -lt 5; $k++) {
        $a = (-90 + $k * 72) * [Math]::PI / 180
        $p += Circulo ($cx + [Math]::Cos($a) * $s * 0.55) ($cy + [Math]::Sin($a) * $s * 0.55) ($s * 0.48)
    }
    (Ruta $p $color) + (Ruta (Circulo $cx $cy ($s * 0.2)) "#D9667F")
}
function Petalo($x, $y, $t, $rot) {
    $c = [Math]::Cos($rot); $s = [Math]::Sin($rot)
    $x2 = $x + $c * $t; $y2 = $y + $s * $t
    $nx = -$s * $t * 0.45; $ny = $c * $t * 0.45
    $mx = ($x + $x2) / 2; $my = ($y + $y2) / 2
    Ruta "M$(N $x),$(N $y) Q$(N ($mx+$nx)),$(N ($my+$ny)) $(N $x2),$(N $y2) Q$(N ($mx-$nx)),$(N ($my-$ny)) $(N $x),$(N $y) z" "#F4C2CF" -alfa 0.9
}
function Vector($nombre, $w, $h, $cuerpo) {
    $xml = "<?xml version=`"1.0`" encoding=`"utf-8`"?>`n<vector xmlns:android=`"http://schemas.android.com/apk/res/android`"`n    android:width=`"$($w)dp`"`n    android:height=`"$($h)dp`"`n    android:viewportWidth=`"$w`"`n    android:viewportHeight=`"$h`">`n$cuerpo</vector>`n"
    [IO.File]::WriteAllText((Join-Path $Destino "$nombre.xml"), $xml, $utf8)
}
function Olas($ancho, $yBase, $r, $filas, $fondo, $linea) {
    $c = ""
    for ($f = 0; $f -lt $filas; $f++) {
        $y = $yBase + $f * ($r * 0.75)
        $offset = if ($f % 2 -eq 0) { $r } else { 0 }
        for ($cx = $offset - 2 * $r; $cx -le $ancho + 2 * $r; $cx += 2 * $r) {
            $c += Ruta "M$(N ($cx-$r)),$(N $y) A$(N $r),$(N $r) 0 0 1 $(N ($cx+$r)),$(N $y) z" $fondo
            foreach ($k in 1, 0.68, 0.36) {
                $rr = $r * $k
                $c += Ruta "M$(N ($cx-$rr+1)),$(N $y) A$(N ($rr-1)),$(N ($rr-1)) 0 0 1 $(N ($cx+$rr-1)),$(N $y)" $null $linea 1.1
            }
        }
    }
    $c
}

$indigo = "#2F3E55"; $washi = "#FFFDF7"; $shu = "#C0392B"; $rama = "#5A3E36"

$c = ""
$c += Ruta (Circulo 262 92 52) $shu
$c += Ruta "M20,236 L148,96 Q158,86 168,88 L192,88 Q202,86 212,96 L340,236 Z" $indigo
$c += Ruta "M148,96 Q158,86 168,88 L192,88 Q202,86 212,96 L226,112 L214,107 L203,119 L192,108 L180,120 L168,108 L157,118 L146,107 L134,112 Z" $washi
$c += Ruta "M70,186 h70 a9,9 0 0 1 0,18 h-70 a9,9 0 0 1 0,-18 z M210,170 h80 a9,9 0 0 1 0,18 h-80 a9,9 0 0 1 0,-18 z" $washi -alfa 0.95
$c += Olas 360 236 16 3 $indigo $washi
$c += "    <group android:translateY=`"22`">`n"
$c += Ruta "M-4,30 C30,26 60,44 96,40 C120,37 138,26 152,18 M58,40 C66,56 70,66 84,74 M108,38 C116,30 122,22 120,10" $null $rama 4
$c += Ruta "M30,30 C36,20 44,16 52,14" $null $rama 2.5
foreach ($fl in @(@(52,14,9), @(96,40,11), @(84,74,9), @(120,10,8), @(150,19,9), @(18,30,8), @(70,46,7), @(130,30,6))) { $c += Flor $fl[0] $fl[1] $fl[2] }
$c += "    </group>`n"
foreach ($pe in @(@(170,40,9,0.4), @(196,62,8,1.9), @(110,96,9,2.6), @(232,40,7,0.9), @(60,110,8,1.2), @(300,150,8,2.2), @(36,150,7,0.2))) { $c += Petalo $pe[0] $pe[1] $pe[2] $pe[3] }
Vector "ilus_login" 360 290 $c

function Torii($x, $y, $e, $color) {
    function P($px, $py) { "$(N ($x + $px * $e)),$(N ($y + $py * $e))" }
    $d = "M$(P 2 14) Q$(P 50 4) $(P 98 14) L$(P 96 22) Q$(P 50 14) $(P 4 22) Z "
    $d += "M$(P 8 24) Q$(P 50 17) $(P 92 24) L$(P 92 29) Q$(P 50 22) $(P 8 29) Z "
    $d += "M$(P 12 36) L$(P 88 36) L$(P 88 43) L$(P 12 43) Z "
    $d += "M$(P 23 22) L$(P 31 22) L$(P 32 100) L$(P 22 100) Z "
    $d += "M$(P 69 22) L$(P 77 22) L$(P 78 100) L$(P 68 100) Z "
    $d += "M$(P 46 24) L$(P 54 24) L$(P 54 36) L$(P 46 36) Z"
    Ruta $d $color
}
Vector "ilus_torii" 100 100 (Torii 0 0 1 "#FF000000")

$marco = "M20,0 H172 A20,20 0 0 1 192,20 V172 A20,20 0 0 1 172,192 H20 A20,20 0 0 1 0,172 V20 A20,20 0 0 1 20,0 Z"
$l = "    <clip-path android:pathData=`"$marco`" />`n"
$l += Ruta $marco "#F6F1E6"
$l += Ruta (Circulo 138 64 32) $shu
$l += Ruta "M8,164 L82,62 Q88,54 94,55 L102,55 Q108,54 112,62 L186,164 Z" $indigo
$l += Ruta "M82,62 Q88,54 94,55 L102,55 Q108,54 112,62 L121,75 L113,71 L106,80 L98,71 L90,80 L82,71 L73,75 Z" $washi
$l += Ruta "M34,118 h34 a6,6 0 0 1 0,12 h-34 a6,6 0 0 1 0,-12 z M118,106 h40 a6,6 0 0 1 0,12 h-40 a6,6 0 0 1 0,-12 z" $washi -alfa 0.95
$l += Olas 192 160 11 3 $indigo $washi
$l += Ruta "M-4,24 C14,20 28,32 48,28 C58,26 66,18 72,12 M30,28 C34,38 38,44 46,48 M14,22 C18,14 22,10 28,8" $null $rama 3
foreach ($fl in @(@(48,28,7), @(72,12,6), @(46,48,6), @(28,8,6), @(62,20,5), @(8,22,5))) { $l += Flor $fl[0] $fl[1] $fl[2] }
foreach ($pe in @(@(86,30,6,0.5), @(30,70,5,1.8), @(170,100,5,2.4))) { $l += Petalo $pe[0] $pe[1] $pe[2] $pe[3] }
$l += Ruta $marco $null "#232220" 6
Vector "logo" 192 192 $l
$s = ""
$s += Ruta "M0,58 C24,52 50,64 80,56 C100,50 116,38 130,30 M50,58 C56,70 62,78 74,84 M96,50 C104,42 108,34 106,22" $null $rama 3.5
foreach ($fl in @(@(80,56,10), @(74,84,9), @(106,22,8), @(130,30,9), @(30,55,8), @(116,44,6))) { $s += Flor $fl[0] $fl[1] $fl[2] }
foreach ($pe in @(@(150,60,8,0.5), @(140,90,7,2.0), @(170,40,6,1.1), @(100,104,7,2.7))) { $s += Petalo $pe[0] $pe[1] $pe[2] $pe[3] }
Vector "ilus_sakura" 180 110 $s

$o = Olas 360 20 14 2 $indigo $washi
Vector "ilus_olas" 360 42 $o
"ok"
