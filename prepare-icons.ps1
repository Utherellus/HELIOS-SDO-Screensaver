$ErrorActionPreference = 'Stop'
Add-Type -AssemblyName System.Drawing
$dest = Join-Path $PSScriptRoot 'app\src\main\res\drawable-nodpi'
New-Item -ItemType Directory -Force $dest | Out-Null
foreach ($wave in @('0193','0304','0171','0211','0131','0335','0094','HMIIC')) {
    $name = 'sun_' + $wave.ToLowerInvariant() + '.png'
    $output = Join-Path $dest $name
    if (Test-Path $output) { continue }
    $temp = [IO.Path]::GetTempFileName()
    $src = $null; $bmp = $null; $g = $null; $path = $null; $brush = $null
    try {
        $url = "https://sdo.gsfc.nasa.gov/assets/img/latest/latest_512_$wave.jpg"
        if ($wave -eq 'HMIIC') { $url = 'https://sdo.gsfc.nasa.gov/assets/img/latest/latest_1024_HMIIC.jpg' }
        Invoke-WebRequest -UseBasicParsing -Uri $url -OutFile $temp -TimeoutSec 60
        $src = [Drawing.Bitmap]::new($temp)
        $bmp = [Drawing.Bitmap]::new(256,256,[Drawing.Imaging.PixelFormat]::Format32bppArgb)
        $g = [Drawing.Graphics]::FromImage($bmp)
        $g.Clear([Drawing.Color]::Transparent)
        $g.SmoothingMode = [Drawing.Drawing2D.SmoothingMode]::AntiAlias
        $g.InterpolationMode = [Drawing.Drawing2D.InterpolationMode]::HighQualityBicubic
        $side = [Math]::Min($src.Width,$src.Height)*0.86
        $brush = [Drawing.TextureBrush]::new($src)
        $scale = [single](256/$side)
        $brush.ScaleTransform($scale,$scale)
        $brush.TranslateTransform([single](-($src.Width-$side)/2),[single](-($src.Height-$side)/2))
        $g.FillEllipse($brush,0,0,256,256)
        $bmp.Save($output,[Drawing.Imaging.ImageFormat]::Png)
        Write-Host "Created $name"
    } finally {
        foreach ($obj in @($brush,$path,$g,$bmp,$src)) { if ($null -ne $obj) { $obj.Dispose() } }
        Remove-Item $temp -ErrorAction SilentlyContinue
    }
}
