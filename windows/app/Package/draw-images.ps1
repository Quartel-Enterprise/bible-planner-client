# Draws the installer's images (Images/) from the logo every app shares. Run it again only when the logo changes.
$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.Drawing
$root = Resolve-Path "$PSScriptRoot\..\..\.."
$logo = [Drawing.Image]::FromFile("$root\shared\icons\bible_planner_logo.png")
$images = "$PSScriptRoot\Images"

# The logo with its corners rounded as in web/public/logo.svg (228 of 1024), in the middle of the image.
function Save-Logo([string] $Name, [int] $Width, [int] $Height, [double] $Share) {
    $image = New-Object Drawing.Bitmap $Width, $Height
    $canvas = [Drawing.Graphics]::FromImage($image)
    $canvas.SmoothingMode = 'AntiAlias'
    $canvas.InterpolationMode = 'HighQualityBicubic'
    $canvas.PixelOffsetMode = 'HighQuality'
    $side = [Math]::Round([Math]::Min($Width, $Height) * $Share)
    $left = [Math]::Floor(($Width - $side) / 2)
    $top = [Math]::Floor(($Height - $side) / 2)
    # Shrunk first, since a brush made of the whole logo would skip pixels.
    $small = New-Object Drawing.Bitmap $logo, $side, $side
    $shrink = [Drawing.Graphics]::FromImage($small)
    $shrink.InterpolationMode = 'HighQualityBicubic'
    $shrink.PixelOffsetMode = 'HighQuality'
    $shrink.Clear([Drawing.Color]::FromArgb(74, 108, 247))
    $shrink.DrawImage($logo, 0, 0, $side, $side)
    $brush = New-Object Drawing.TextureBrush $small
    $brush.TranslateTransform($left, $top)
    $corner = $side * 228 / 1024 * 2
    $shape = New-Object Drawing.Drawing2D.GraphicsPath
    $shape.AddArc($left, $top, $corner, $corner, 180, 90)
    $shape.AddArc($left + $side - $corner, $top, $corner, $corner, 270, 90)
    $shape.AddArc($left + $side - $corner, $top + $side - $corner, $corner, $corner, 0, 90)
    $shape.AddArc($left, $top + $side - $corner, $corner, $corner, 90, 90)
    $shape.CloseFigure()
    $canvas.FillPath($brush, $shape)
    $image.Save("$images\$Name.png", [Drawing.Imaging.ImageFormat]::Png)
    foreach ($used in $shape, $brush, $shrink, $small, $canvas, $image) { $used.Dispose() }
}

foreach ($scale in 100, 200, 400) {
    $by = $scale / 100
    Save-Logo "StoreLogo.scale-$scale" (50 * $by) (50 * $by) 1
    Save-Logo "Square44x44Logo.scale-$scale" (44 * $by) (44 * $by) 1
    Save-Logo "Square150x150Logo.scale-$scale" (150 * $by) (150 * $by) 0.5
    Save-Logo "Wide310x150Logo.scale-$scale" (310 * $by) (150 * $by) 0.5
}
# The taskbar and the Start menu: without the "unplated" ones Windows puts the icon on a square of the accent color.
foreach ($size in 16, 24, 32, 48, 256) {
    Save-Logo "Square44x44Logo.targetsize-$size" $size $size 1
    Save-Logo "Square44x44Logo.targetsize-${size}_altform-unplated" $size $size 1
    Save-Logo "Square44x44Logo.targetsize-${size}_altform-lightunplated" $size $size 1
}
$logo.Dispose()
