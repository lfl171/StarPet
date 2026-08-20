# ============================================================
# StarPet 素材生成器 v5 —— 高清萌系像素（HD Pixel Art）
#
# 核心理念：高分辨率画布(96×96) + 小比例角色(占画布~65%) + 多层色阶
# 每个部位 4~6 层颜色（阴影/过渡/高光），曲线边缘抗锯齿，精致高光。
# 96×96 网格 × 3 渲染 = 288×288 PNG（清晰锐利，无模糊放大）。
#
# 角色规格（按需求定制）：
#   👦 小男孩 雾蓝+奶茶白+亚麻棕：4层渐变发+十字星高光眼+白卫衣雾蓝开衫罗纹
#   👧 小女孩 樱花粉+香芋紫+珍珠白：双马尾渐变挑染+银河眼+4层渐变腮红+洛丽塔裙
#   🐥 小鸡   奶油黄+淡橘+白：炸毛破边+抬翅橙影+豆豆眼高光+脚趾缝
#   🐱 小猫   海豹双色：毛流交错+星空蓝竖瞳眼+流星高光+梅花肉垫+红项圈金铃
#   🐶 小狗   焦糖棕+奶白+豆沙粉：垂耳碎点+3层立体鼻头+W嘴吐舌+尾巴残影
#
# 保留：5 角色 × 3 形态动画 + 换装图层 + 自动描边 + 语言库
# 运行： powershell -ExecutionPolicy Bypass -File tools/generate_assets.ps1
# ============================================================
Add-Type -AssemblyName System.Drawing

$OutRoot = Join-Path $PSScriptRoot "..\app\src\main\assets"

# ---------------- 调色板 ----------------
$PALETTE = @{
    "." = @(0, 0, 0, 0)
    "N"  = @(255, 38, 32, 41)      # 通用描边
    "W"  = @(255, 255, 255, 255)   # 白
    # 皮肤（奶茶白系）
    "S"  = @(255, 252, 235, 210)
    "S2" = @(255, 242, 217, 180)
    "S3" = @(255, 255, 246, 232)
    "OS" = @(255, 201, 168, 126)
    # 男孩 亚麻棕发
    "H1" = @(255, 139, 111, 71)
    "H2" = @(255, 107, 84, 54)
    "H3" = @(255, 168, 138, 92)
    "H4" = @(255, 201, 168, 120)
    "H5" = @(255, 226, 200, 150)
    # 男孩 服装
    "WH"  = @(255, 245, 242, 236)
    "WH2" = @(255, 224, 218, 208)
    "C"   = @(255, 168, 196, 216)
    "C2"  = @(255, 139, 169, 190)
    "C3"  = @(255, 194, 218, 234)
    "C4"  = @(255, 110, 140, 163)
    "PT"  = @(255, 74, 90, 112)
    "SH"  = @(255, 58, 70, 88)
    # 男孩 眼睛（灰蓝）
    "EI"  = @(255, 122, 157, 191)
    "EI2" = @(255, 91, 126, 158)
    "EI3" = @(255, 168, 198, 224)
    "PU"  = @(255, 43, 55, 71)
    # 女孩 头发（樱花粉→香芋紫）
    "G1" = @(255, 217, 160, 184)
    "G2" = @(255, 184, 126, 152)
    "G3" = @(255, 240, 195, 212)
    "G4" = @(255, 181, 127, 217)
    "G5" = @(255, 154, 111, 208)
    "G6" = @(255, 255, 224, 236)
    # 女孩 银河眼
    "GE1" = @(255, 196, 160, 232)
    "GE2" = @(255, 154, 111, 208)
    "GE3" = @(255, 232, 200, 248)
    "GP"  = @(255, 58, 46, 80)
    # 女孩 腮红 4 层
    "BL1" = @(255, 255, 179, 201)
    "BL2" = @(255, 255, 144, 181)
    "BL3" = @(255, 255, 111, 159)
    "BL4" = @(255, 232, 90, 140)
    # 女孩 裙装
    "DR"  = @(255, 255, 233, 242)
    "DR2" = @(255, 255, 211, 228)
    "DR3" = @(255, 255, 174, 203)
    "BE"  = @(255, 255, 123, 169)
    "V"   = @(255, 245, 106, 154)    # 深粉
    "D"   = @(255, 169, 123, 80)     # 木桌棕
    "P"   = @(255, 255, 123, 169)    # 粉
    "CB"  = @(255, 91, 155, 255)     # 蓝衣
    "CB2" = @(255, 62, 123, 234)     # 蓝衣深
    "CB3" = @(255, 135, 206, 250)    # 蓝衣浅
    "CY"  = @(255, 255, 217, 61)     # 黄衣
    "CY2" = @(255, 245, 197, 24)     # 黄衣深
    "CY3" = @(255, 255, 233, 138)    # 黄衣浅
    "CG"  = @(255, 126, 217, 87)     # 绿衣
    "CG2" = @(255, 92, 184, 62)      # 绿衣深
    "CG3" = @(255, 165, 232, 126)    # 绿衣浅
    "ZL"  = @(255, 176, 143, 255)    # 浅紫(帽子高光)
    "FX"  = @(255, 240, 138, 60)     # 狐狸橙
    "FX2" = @(255, 200, 96, 40)      # 狐狸橙深
    # 小鸡
    "Y1" = @(255, 255, 233, 168)
    "Y2" = @(255, 245, 212, 120)
    "Y3" = @(255, 232, 185, 92)
    "Y4" = @(255, 255, 246, 214)
    "OW" = @(255, 255, 179, 92)
    "OT" = @(255, 232, 147, 111)
    "FT" = @(255, 255, 176, 138)
    "B1" = @(255, 232, 185, 92)
    # 小猫 海豹双色
    "F1" = @(255, 247, 239, 224)
    "F2" = @(255, 240, 228, 206)
    "F3" = @(255, 255, 249, 238)
    "BR1" = @(255, 107, 74, 53)
    "BR2" = @(255, 138, 98, 72)
    "BR3" = @(255, 84, 56, 42)
    "ICE"  = @(255, 126, 200, 232)
    "ICE2" = @(255, 74, 159, 200)
    "PAD"  = @(255, 255, 176, 192)
    "PAD2" = @(255, 232, 143, 165)
    "COL"  = @(255, 232, 93, 93)
    "BEL"  = @(255, 255, 213, 79)
    # 小狗
    "CR1" = @(255, 201, 138, 91)
    "CR2" = @(255, 168, 110, 68)
    "CR3" = @(255, 229, 180, 136)
    "CRM" = @(255, 247, 233, 216)
    "CRM2" = @(255, 239, 220, 196)
    "EA"  = @(255, 217, 166, 120)
    "EA2" = @(255, 240, 200, 160)
    "NS"  = @(255, 43, 38, 46)
    "NS1" = @(255, 110, 104, 114)
    "NS2" = @(255, 154, 146, 156)
    "NS3" = @(255, 196, 188, 198)
    "TG"  = @(255, 245, 168, 184)
    "TG2" = @(255, 232, 143, 165)
    # 道具/特效
    "R"  = @(255, 255, 168, 192)
    "M"  = @(255, 179, 92, 86)
    "T"  = @(255, 255, 215, 0)
    "O"  = @(255, 255, 154, 61)
    "J"  = @(255, 126, 217, 87)
    "Z"  = @(255, 138, 92, 245)
    "C9" = @(255, 135, 206, 250)
}

$OUTLINE_KEY = "N"
$GSIZE = 96

# ---------------- 网格工具（96×96） ----------------

function New-Grid {
    $g = @()
    for ($i = 0; $i -lt $GSIZE; $i++) {
        $row = @()
        for ($j = 0; $j -lt $GSIZE; $j++) { $row += "." }
        $g += ,$row
    }
    return ,$g
}

function Grid-Set($grid, [int]$x, [int]$y, [string]$color) {
    if ($y -ge 0 -and $y -lt $GSIZE -and $x -ge 0 -and $x -lt $GSIZE) {
        $grid[$y][$x] = $color
    }
    return $grid
}

function Grid-Get($grid, [int]$x, [int]$y) {
    if ($y -ge 0 -and $y -lt $GSIZE -and $x -ge 0 -and $x -lt $GSIZE) {
        return $grid[$y][$x]
    }
    return "."
}

function Grid-Fill($grid, [int]$x0, [int]$y0, [int]$x1, [int]$y1, [string]$color) {
    for ($y = $y0; $y -le $y1; $y++) {
        for ($x = $x0; $x -le $x1; $x++) { $grid = Grid-Set $grid $x $y $color }
    }
    return $grid
}

# 填充椭圆
function Grid-Ellipse($grid, [float]$cx, [float]$cy, [float]$rx, [float]$ry, [string]$color) {
    for ($y = [int][Math]::Floor($cy - $ry); $y -le [int][Math]::Ceiling($cy + $ry); $y++) {
        $dy = ($y - $cy) / $ry
        if ([Math]::Abs($dy) -gt 1) { continue }
        $half = [int][Math]::Floor($rx * [Math]::Sqrt(1 - $dy * $dy))
        for ($x = [int][Math]::Floor($cx - $half); $x -le [int][Math]::Ceiling($cx + $half); $x++) {
            $grid = Grid-Set $grid $x $y $color
        }
    }
    return $grid
}

# 三角形填充
function Grid-Tri($grid, [int]$x1, [int]$y1, [int]$x2, [int]$y2, [int]$x3, [int]$y3, [string]$color) {
    $minX = [Math]::Max(0, [Math]::Min($x1, [Math]::Min($x2, $x3)))
    $maxX = [Math]::Min($GSIZE - 1, [Math]::Max($x1, [Math]::Max($x2, $x3)))
    $minY = [Math]::Max(0, [Math]::Min($y1, [Math]::Min($y2, $y3)))
    $maxY = [Math]::Min($GSIZE - 1, [Math]::Max($y1, [Math]::Max($y2, $y3)))
    for ($y = $minY; $y -le $maxY; $y++) {
        for ($x = $minX; $x -le $maxX; $x++) {
            # 重心坐标法判断点是否在三角形内
            $d1 = ($x - $x2) * ($y1 - $y2) - ($x1 - $x2) * ($y - $y2)
            $d2 = ($x - $x3) * ($y2 - $y3) - ($x2 - $x3) * ($y - $y3)
            $d3 = ($x - $x1) * ($y3 - $y1) - ($x3 - $x1) * ($y - $y1)
            $hasNeg = ($d1 -lt 0) -or ($d2 -lt 0) -or ($d3 -lt 0)
            $hasPos = ($d1 -gt 0) -or ($d2 -gt 0) -or ($d3 -gt 0)
            if (-not ($hasNeg -and $hasPos)) { $grid = Grid-Set $grid $x $y $color }
        }
    }
    return $grid
}

# 自动描边
function Add-Outline($grid) {
    $src = @()
    for ($i = 0; $i -lt $GSIZE; $i++) { $src += ,($grid[$i].Clone()) }
    for ($y = 0; $y -lt $GSIZE; $y++) {
        $row = $src[$y]
        for ($x = 0; $x -lt $GSIZE; $x++) {
            if ($row[$x] -ne ".") { continue }
            $has = ($x -gt 0 -and $row[$x - 1] -ne ".") -or ($x -lt ($GSIZE - 1) -and $row[$x + 1] -ne ".") -or
                   ($y -gt 0 -and $src[$y - 1][$x] -ne ".") -or ($y -lt ($GSIZE - 1) -and $src[$y + 1][$x] -ne ".")
            if ($has) { $grid[$y][$x] = $OUTLINE_KEY }
        }
    }
    return $grid
}

function Render-Grid($grid) {
    $scale = 3
    $size = $GSIZE * $scale
    $bmp = New-Object System.Drawing.Bitmap($size, $size, [System.Drawing.Imaging.PixelFormat]::Format32bppArgb)
    $g = [System.Drawing.Graphics]::FromImage($bmp)
    $g.SmoothingMode = [System.Drawing.Drawing2D.SmoothingMode]::None
    $g.Clear([System.Drawing.Color]::Transparent)
    $brushCache = @{}
    for ($y = 0; $y -lt $GSIZE; $y++) {
        $row = $grid[$y]
        for ($x = 0; $x -lt $GSIZE; $x++) {
            $key = $row[$x]
            if ($key -eq ".") { continue }
            if (-not $brushCache.ContainsKey($key)) {
                if (-not $PALETTE.ContainsKey($key)) { throw "未知颜色键 '$key' @ ($x,$y)" }
                $cc = $PALETTE[$key]
                $brushCache[$key] = New-Object System.Drawing.SolidBrush ([System.Drawing.Color]::FromArgb($cc[0], $cc[1], $cc[2], $cc[3]))
            }
            $g.FillRectangle($brushCache[$key], $x * $scale, $y * $scale, $scale, $scale)
        }
    }
    foreach ($b in $brushCache.Values) { $b.Dispose() }
    $g.Dispose()
    return $bmp
}

function Save-Bitmap($bmp, $path) {
    $dir = Split-Path $path -Parent
    New-Item -ItemType Directory -Force -Path $dir | Out-Null
    $bmp.Save($path, [System.Drawing.Imaging.ImageFormat]::Png)
    $bmp.Dispose()
}

function Grid-To-Bmp($grid, [bool]$outline = $true) {
    if ($outline) { $grid = Add-Outline $grid }
    return (Render-Grid $grid)
}

# ---------------- 通用五官（96×96 精致版） ----------------

# 眼睛：iris 颜色组，mode = open/closed/happy/shy/sleep/surprised
function Draw-Eyes($grid, [int]$ex, [int]$ey, $irisA, $irisB, $irisC, [string]$pupil, [string]$mode = "open") {
    switch ($mode) {
        "closed" {
            $grid = Grid-Fill $grid ($ex - 4) ($ey + 1) ($ex + 4) ($ey + 1) $pupil
            return $grid
        }
        "happy" {
            # ^ ^ 弯眼（上弧）
            for ($i = -3; $i -le 3; $i++) {
                $yy = $ey - [int][Math]::Abs($i)
                $grid = Grid-Set $grid ($ex + $i) $yy $pupil
            }
            return $grid
        }
        "shy" {
            # ∪ ∪ 眼（下弧）
            for ($i = -3; $i -le 3; $i++) {
                $yy = $ey + [int][Math]::Abs($i) - 1
                $grid = Grid-Set $grid ($ex + $i) $yy $pupil
            }
            return $grid
        }
        "sleep" {
            $grid = Grid-Fill $grid ($ex - 4) ($ey + 1) ($ex + 4) ($ey + 1) $pupil
            return $grid
        }
        default { # open：多层虹膜 + 高光
            # 眼白/眼眶
            $grid = Grid-Ellipse $grid $ex $ey 6 5 "W"
            $grid = Grid-Ellipse $grid $ex $ey 5.5 4.5 "W"
            # 虹膜（上亮下暗）
            $grid = Grid-Ellipse $grid $ex ($ey + 1) 4.5 4 $irisC
            $grid = Grid-Ellipse $grid $ex ($ey + 2) 4.5 3 $irisA
            $grid = Grid-Ellipse $grid $ex ($ey + 3) 4 2.5 $irisB
            # 瞳孔
            $grid = Grid-Ellipse $grid $ex ($ey + 2) 2.2 2.6 $pupil
            # 高光：2x2 左上 + 1px 右下 + 十字星
            $grid = Grid-Fill $grid ($ex - 3) ($ey - 2) ($ex - 2) ($ey - 1) "W"
            $grid = Grid-Set $grid ($ex + 3) ($ey + 2) "W"
            # 十字星
            $grid = Grid-Set $grid $ex ($ey - 3) "W"
            $grid = Grid-Set $grid ($ex - 1) ($ey - 2) "W"
            $grid = Grid-Set $grid ($ex + 1) ($ey - 2) "W"
            return $grid
        }
    }
}

function Draw-Blush($grid, [int]$bx, [int]$by, [string]$color = "R", [int]$w = 5) {
    $grid = Grid-Fill $grid $bx $by ($bx + $w - 1) ($by + 1) $color
    return $grid
}

# ---------------- 角色绘制 ----------------
# 所有角色共用几何：头(48,40,rx21,ry18) 身体(48,74) 画布 96×96

function Draw-Boy($grid, [string]$eye = "open", [string]$mouth = "smile", [int]$blush = 1) {
    # 身体：白卫衣 + 雾蓝开衫
    $grid = Grid-Ellipse $grid 48 74 22 17 "WH"
    $grid = Grid-Ellipse $grid 48 79 19 12 "WH2"
    $grid = Grid-Fill $grid 27 62 33 88 "C"
    $grid = Grid-Fill $grid 63 62 69 88 "C"
    $grid = Grid-Fill $grid 29 61 67 65 "C"
    # 开衫罗纹
    foreach ($yy in @(68, 72, 76, 80, 84)) {
        $grid = Grid-Set $grid 28 $yy "C4"; $grid = Grid-Set $grid 31 $yy "C3"
        $grid = Grid-Set $grid 64 $yy "C4"; $grid = Grid-Set $grid 67 $yy "C3"
    }
    # 圆领
    $grid = Grid-Fill $grid 41 59 55 61 "WH"
    $grid = Grid-Fill $grid 42 62 54 62 "WH2"
    # 手臂（袖）
    $grid = Grid-Fill $grid 24 63 30 82 "C"
    $grid = Grid-Fill $grid 66 63 72 82 "C"
    # 手
    $grid = Grid-Ellipse $grid 27 84 4 3 "S"
    $grid = Grid-Ellipse $grid 69 84 4 3 "S"
    # 裤 + 鞋
    $grid = Grid-Fill $grid 37 85 44 89 "PT"
    $grid = Grid-Fill $grid 52 85 59 89 "PT"
    $grid = Grid-Fill $grid 35 88 46 91 "SH"
    $grid = Grid-Fill $grid 50 88 61 91 "SH"
    # 脖子
    $grid = Grid-Fill $grid 42 58 54 62 "S"
    $grid = Grid-Fill $grid 42 61 54 61 "S2"
    # 头
    $grid = Grid-Ellipse $grid 48 40 21 18 "S"
    $grid = Grid-Ellipse $grid 48 45 18 12 "S2"
    $grid = Grid-Ellipse $grid 45 34 12 8 "S3"
    # 头发（亚麻棕 4 层）
    $grid = Grid-Ellipse $grid 48 36 23 20 "H2"
    $grid = Grid-Ellipse $grid 48 34 20 17 "H1"
    $grid = Grid-Ellipse $grid 48 31 16 13 "H3"
    # 米金高光条（条状渐变）
    $grid = Grid-Ellipse $grid 37 25 4 7 "H4"
    $grid = Grid-Ellipse $grid 46 23 4 7 "H4"
    $grid = Grid-Ellipse $grid 55 26 4 7 "H5"
    # 刘海分叉（额头三角镂空）
    $grid = Grid-Tri $grid 44 33 52 33 48 27 "S"
    # 脸
    $grid = Draw-Eyes $grid 37 42 "EI2" "EI" "EI3" "PU" $eye
    $grid = Draw-Eyes $grid 59 42 "EI2" "EI" "EI3" "PU" $eye
    # 眉毛
    $grid = Grid-Fill $grid 32 37 41 37 "H2"
    $grid = Grid-Fill $grid 55 37 64 37 "H2"
    if ($blush -ge 1) { $grid = Draw-Blush $grid 29 47 "R" 6; $grid = Draw-Blush $grid 61 47 "R" 6 }
    # 嘴巴
    if ($mouth -eq "open") {
        $grid = Grid-Fill $grid 44 49 52 52 "M"
        $grid = Grid-Fill $grid 45 52 51 52 "V"
    } elseif ($mouth -eq "o") {
        $grid = Grid-Ellipse $grid 48 50 3 3 "M"
    } else {
        $grid = Grid-Set $grid 45 49 "M"; $grid = Grid-Set $grid 48 50 "M"; $grid = Grid-Set $grid 51 49 "M"
    }
    # 鼻尖点光
    $grid = Grid-Set $grid 48 47 "OS"
    return $grid
}

function Draw-Girl($grid, [string]$eye = "open", [string]$mouth = "smile", [int]$blush = 2) {
    # 双马尾（粉→紫渐变挑染）
    $grid = Grid-Ellipse $grid 22 58 9 17 "G1"
    $grid = Grid-Ellipse $grid 74 58 9 17 "G1"
    $grid = Grid-Ellipse $grid 22 66 8 9 "G3"
    $grid = Grid-Ellipse $grid 74 66 8 9 "G3"
    $grid = Grid-Ellipse $grid 22 74 8 7 "G4"
    $grid = Grid-Ellipse $grid 74 74 8 7 "G4"
    $grid = Grid-Ellipse $grid 22 80 7 4 "G5"
    $grid = Grid-Ellipse $grid 74 80 7 4 "G5"
    # 身体：洛丽塔裙
    $grid = Grid-Ellipse $grid 48 72 20 16 "DR"
    # 裙摆（A字）
    $grid = Grid-Tri $grid 30 72 66 72 48 92 "DR2"
    $grid = Grid-Tri $grid 32 74 64 74 48 90 "DR3"
    # 蕾丝边（白色点阵）
    foreach ($x in @(30, 34, 38, 42, 46, 50, 54, 58, 62, 66)) { $grid = Grid-Set $grid $x 88 "W"; $grid = Grid-Set $grid ($x + 1) 89 "W" }
    # 蝴蝶结腰带
    $grid = Grid-Fill $grid 43 70 53 72 "BE"
    $grid = Grid-Tri $grid 40 69 46 69 43 74 "BE"
    $grid = Grid-Tri $grid 50 69 56 69 53 74 "BE"
    $grid = Grid-Set $grid 48 71 "V"
    # 袖子 + 手
    $grid = Grid-Ellipse $grid 27 68 6 8 "DR3"
    $grid = Grid-Ellipse $grid 69 68 6 8 "DR3"
    $grid = Grid-Ellipse $grid 27 77 4 3 "S"
    $grid = Grid-Ellipse $grid 69 77 4 3 "S"
    # 脖子
    $grid = Grid-Fill $grid 42 58 54 62 "S"
    # 头
    $grid = Grid-Ellipse $grid 48 40 21 18 "S"
    $grid = Grid-Ellipse $grid 48 45 18 12 "S2"
    $grid = Grid-Ellipse $grid 45 34 12 8 "S3"
    # 刘海（厚实）
    $grid = Grid-Ellipse $grid 48 34 22 17 "G2"
    $grid = Grid-Ellipse $grid 48 31 19 14 "G1"
    $grid = Grid-Ellipse $grid 48 28 15 10 "G3"
    # 高光
    $grid = Grid-Ellipse $grid 40 24 3 6 "G6"
    $grid = Grid-Ellipse $grid 53 25 3 6 "G6"
    # 脸
    # 银河眼
    $grid = Grid-Ellipse $grid 37 42 6.5 5.5 "W"
    $grid = Grid-Ellipse $grid 37 43 5.5 4.5 "GE2"
    $grid = Grid-Ellipse $grid 37 42 4.5 3.5 "GE1"
    $grid = Grid-Ellipse $grid 37 43 3.2 2.6 "GE3"
    $grid = Grid-Ellipse $grid 37 43 1.8 2.2 "GP"
    $grid = Grid-Ellipse $grid 59 42 6.5 5.5 "W"
    $grid = Grid-Ellipse $grid 59 43 5.5 4.5 "GE2"
    $grid = Grid-Ellipse $grid 59 42 4.5 3.5 "GE1"
    $grid = Grid-Ellipse $grid 59 43 3.2 2.6 "GE3"
    $grid = Grid-Ellipse $grid 59 43 1.8 2.2 "GP"
    # 银河眼高光
    $grid = Grid-Fill $grid 34 39 35 40 "W"
    $grid = Grid-Fill $grid 56 39 57 40 "W"
    $grid = Grid-Set $grid 39 44 "W"; $grid = Grid-Set $grid 61 44 "W"
    $grid = Grid-Set $grid 37 38 "W"; $grid = Grid-Set $grid 59 38 "W"
    # 睫毛（上翘）
    $grid = Grid-Set $grid 31 39 "GE2"; $grid = Grid-Set $grid 43 39 "GE2"
    $grid = Grid-Set $grid 53 39 "GE2"; $grid = Grid-Set $grid 65 39 "GE2"
    # 渐变腮红（4 层横跨）
    if ($blush -ge 1) {
        $grid = Grid-Fill $grid 30 45 36 45 "BL4"
        $grid = Grid-Fill $grid 29 46 37 46 "BL3"
        $grid = Grid-Fill $grid 30 47 36 47 "BL2"
        $grid = Grid-Fill $grid 31 48 35 48 "BL1"
        $grid = Grid-Fill $grid 60 45 66 45 "BL4"
        $grid = Grid-Fill $grid 59 46 67 46 "BL3"
        $grid = Grid-Fill $grid 60 47 66 47 "BL2"
        $grid = Grid-Fill $grid 61 48 65 48 "BL1"
    }
    # 嘴巴
    if ($mouth -eq "open") {
        $grid = Grid-Fill $grid 44 49 52 52 "M"
        $grid = Grid-Fill $grid 45 52 51 53 "TG"
    } elseif ($mouth -eq "o") {
        $grid = Grid-Ellipse $grid 48 50 3 3 "M"
    } else {
        $grid = Grid-Set $grid 45 49 "M"; $grid = Grid-Set $grid 48 50 "M"; $grid = Grid-Set $grid 51 49 "M"
    }
    $grid = Grid-Set $grid 48 47 "OS"
    return $grid
}

function Draw-Chick($grid, [string]$eye = "open", [int]$peck = 0, [string]$beakMode = "closed") {
    # 呆毛
    $grid = Grid-Set $grid 48 29 "Y3"
    $grid = Grid-Set $grid 49 28 "Y3"
    # 身体绒球
    $grid = Grid-Ellipse $grid 48 58 25 22 "Y1"
    $grid = Grid-Ellipse $grid 48 66 22 14 "Y2"
    $grid = Grid-Ellipse $grid 48 50 19 12 "Y4"
    # 炸毛破边（凸出 1-2px 的毛点）
    foreach ($p in @(@(24,38),@(24,42),@(25,46),@(26,50),@(27,54),@(29,58),@(31,62),@(34,66),@(38,69),@(43,71),@(48,72),@(53,71),@(58,69),@(62,66),@(65,62),@(67,58),@(69,54),@(70,50),@(71,46),@(72,42),@(72,38),@(71,34),@(69,30),@(66,27),@(62,25),@(57,24),@(52,23),@(48,23),@(44,24),@(40,25),@(35,27),@(31,30),@(27,34))) {
        $grid = Grid-Set $grid $p[0] $p[1] "Y1"
    }
    # 翅膀（抬起，橙影 + 白点边）
    $grid = Grid-Ellipse $grid 23 62 8 6 "Y3"
    $grid = Grid-Ellipse $grid 24 64 5 4 "OW"
    $grid = Grid-Ellipse $grid 73 62 8 6 "Y3"
    $grid = Grid-Ellipse $grid 72 64 5 4 "OW"
    foreach ($pp in @(@(17,62),@(19,60),@(21,58),@(79,62),@(77,60),@(75,58))) { $grid = Grid-Set $grid $pp[0] $pp[1] "W" }
    # 脚（肉色 + 脚趾缝）
    $grid = Grid-Fill $grid 38 82 46 87 "FT"
    $grid = Grid-Fill $grid 50 82 58 87 "FT"
    $grid = Grid-Set $grid 41 87 "OT"; $grid = Grid-Set $grid 43 87 "OT"
    $grid = Grid-Set $grid 53 87 "OT"; $grid = Grid-Set $grid 55 87 "OT"
    # 眼睛（豆豆眼 + 高光）
    if ($eye -eq "closed") {
        $grid = Grid-Fill $grid 37 47 41 47 "NS"
        $grid = Grid-Fill $grid 55 47 59 47 "NS"
    } else {
        $grid = Grid-Fill $grid 36 45 41 49 "NS"
        $grid = Grid-Fill $grid 55 45 60 49 "NS"
        $grid = Grid-Set $grid 37 46 "W"; $grid = Grid-Set $grid 56 46 "W"
        $grid = Grid-Set $grid 39 45 "W"; $grid = Grid-Set $grid 58 45 "W"
    }
    # 腮红
    $grid = Draw-Blush $grid 31 51 "R" 5
    $grid = Draw-Blush $grid 60 51 "R" 5
    # 喙
    $by = 52 + $peck
    if ($beakMode -eq "open") {
        $grid = Grid-Tri $grid 45 ($by - 1) 51 ($by - 1) 48 ($by + 1) "O"
        $grid = Grid-Tri $grid 46 ($by + 1) 50 ($by + 1) 48 ($by + 3) "OT"
    } else {
        $grid = Grid-Tri $grid 45 $by 51 $by 48 ($by + 2) "O"
    }
    return $grid
}

function Draw-Kitty($grid, [string]$eye = "open", [string]$tailMode = "normal") {
    # 尾巴盘绕（身下）
    $grid = Grid-Ellipse $grid 48 86 20 5 "BR1"
    $grid = Grid-Ellipse $grid 48 84 18 4 "BR2"
    # 身体
    $grid = Grid-Ellipse $grid 48 72 22 17 "F1"
    $grid = Grid-Ellipse $grid 48 78 19 11 "F2"
    # 背部棕斑 + 毛流交错
    $grid = Grid-Ellipse $grid 48 64 17 10 "BR2"
    foreach ($pp in @(@(36,60),@(40,58),@(44,57),@(52,57),@(56,58),@(60,60),@(38,64),@(58,64),@(40,68),@(56,68),@(44,72),@(52,72))) {
        $grid = Grid-Set $grid $pp[0] $pp[1] "F1"
    }
    # 前爪（梅花肉垫）
    $grid = Grid-Fill $grid 34 86 44 90 "F1"
    $grid = Grid-Fill $grid 52 86 62 90 "F1"
    $grid = Grid-Ellipse $grid 37 88 2 2 "PAD"; $grid = Grid-Set $grid 37 89 "PAD2"
    $grid = Grid-Ellipse $grid 41 88 2 2 "PAD"; $grid = Grid-Set $grid 41 89 "PAD2"
    $grid = Grid-Ellipse $grid 55 88 2 2 "PAD"; $grid = Grid-Set $grid 55 89 "PAD2"
    $grid = Grid-Ellipse $grid 59 88 2 2 "PAD"; $grid = Grid-Set $grid 59 89 "PAD2"
    $grid = Grid-Ellipse $grid 39 90 3 2 "PAD"; $grid = Grid-Set $grid 39 90 "PAD2"
    $grid = Grid-Ellipse $grid 57 90 3 2 "PAD"; $grid = Grid-Set $grid 57 90 "PAD2"
    # 脖子 + 项圈
    $grid = Grid-Fill $grid 42 58 54 62 "F1"
    $grid = Grid-Fill $grid 33 60 63 62 "COL"
    $grid = Grid-Ellipse $grid 48 64 4 4 "BEL"
    $grid = Grid-Set $grid 47 62 "O"; $grid = Grid-Set $grid 49 63 "O"
    # 头
    $grid = Grid-Ellipse $grid 48 42 22 18 "F1"
    $grid = Grid-Ellipse $grid 48 47 19 12 "F2"
    # 脸面罩棕斑（眼周）
    $grid = Grid-Ellipse $grid 37 45 7 6 "BR2"
    $grid = Grid-Ellipse $grid 59 45 7 6 "BR2"
    foreach ($pp in @(@(33,42),@(43,42),@(55,42),@(63,42),@(35,48),@(41,48),@(57,48),@(63,48))) {
        $grid = Grid-Set $grid $pp[0] $pp[1] "F1"
    }
    # 耳朵（大尖耳）
    $grid = Grid-Tri $grid 30 24 42 20 40 36 "F1"
    $grid = Grid-Tri $grid 66 24 54 20 56 36 "F1"
    $grid = Grid-Tri $grid 33 27 40 24 38 34 "PAD"
    $grid = Grid-Tri $grid 63 27 56 24 58 34 "PAD"
    # 眼睛（星空蓝大眼 + 竖瞳 + 流星高光）
    if ($eye -eq "closed") {
        $grid = Grid-Fill $grid 32 45 42 45 "NS"
        $grid = Grid-Fill $grid 54 45 64 45 "NS"
    } else {
        $grid = Grid-Ellipse $grid 37 45 8 9 "W"
        $grid = Grid-Ellipse $grid 37 46 7 8 "ICE"
        $grid = Grid-Ellipse $grid 37 48 6 5 "ICE2"
        $grid = Grid-Ellipse $grid 59 45 8 9 "W"
        $grid = Grid-Ellipse $grid 59 46 7 8 "ICE"
        $grid = Grid-Ellipse $grid 59 48 6 5 "ICE2"
        # 竖瞳
        $grid = Grid-Fill $grid 36 42 38 49 "NS"
        $grid = Grid-Fill $grid 58 42 60 49 "NS"
        # 流星高光（5-6 个小白点）
        $grid = Grid-Set $grid 32 40 "W"; $grid = Grid-Set $grid 33 41 "W"
        $grid = Grid-Set $grid 40 39 "W"; $grid = Grid-Set $grid 41 40 "W"
        $grid = Grid-Set $grid 34 43 "W"; $grid = Grid-Set $grid 35 44 "W"
        $grid = Grid-Set $grid 41 46 "W"
        $grid = Grid-Set $grid 54 40 "W"; $grid = Grid-Set $grid 55 41 "W"
        $grid = Grid-Set $grid 62 39 "W"; $grid = Grid-Set $grid 63 40 "W"
        $grid = Grid-Set $grid 56 43 "W"; $grid = Grid-Set $grid 57 44 "W"
        $grid = Grid-Set $grid 63 46 "W"
    }
    # 鼻子 + 胡须
    $grid = Grid-Tri $grid 46 51 50 51 48 53 "PAD2"
    $grid = Grid-Set $grid 34 48 "W"; $grid = Grid-Set $grid 32 49 "W"
    $grid = Grid-Set $grid 62 48 "W"; $grid = Grid-Set $grid 64 49 "W"
    $grid = Grid-Set $grid 34 51 "W"; $grid = Grid-Set $grid 32 52 "W"
    $grid = Grid-Set $grid 62 51 "W"; $grid = Grid-Set $grid 64 52 "W"
    # 腮红
    $grid = Draw-Blush $grid 29 51 "R" 4
    $grid = Draw-Blush $grid 63 51 "R" 4
    # 嘴
    $grid = Grid-Set $grid 45 55 "NS"; $grid = Grid-Set $grid 51 55 "NS"; $grid = Grid-Set $grid 48 56 "NS"
    return $grid
}

function Draw-Puppy($grid, [string]$eye = "open", [string]$mouthMode = "w") {
    # 尾巴（残影 2 层）
    $grid = Grid-Ellipse $grid 74 64 5 4 "CR3"
    $grid = Grid-Ellipse $grid 71 66 5 4 "CR1"
    $grid = Grid-Ellipse $grid 68 68 5 4 "CR2"
    # 身体
    $grid = Grid-Ellipse $grid 48 74 22 17 "CRM"
    $grid = Grid-Ellipse $grid 48 80 19 11 "CRM2"
    # 焦糖背
    $grid = Grid-Ellipse $grid 48 66 18 10 "CR1"
    # 脚
    $grid = Grid-Ellipse $grid 39 88 6 4 "CRM"
    $grid = Grid-Ellipse $grid 57 88 6 4 "CRM"
    $grid = Grid-Ellipse $grid 41 91 6 2 "CR2"
    $grid = Grid-Ellipse $grid 55 91 6 2 "CR2"
    # 脖子
    $grid = Grid-Fill $grid 42 58 54 62 "CRM"
    # 头
    $grid = Grid-Ellipse $grid 48 44 22 18 "CRM"
    $grid = Grid-Ellipse $grid 48 49 19 12 "CRM2"
    # 头顶焦糖
    $grid = Grid-Ellipse $grid 48 37 17 9 "CR1"
    # 耳朵（大三角垂耳 + 碎点）
    $grid = Grid-Tri $grid 28 22 40 18 36 44 "CR2"
    $grid = Grid-Tri $grid 68 22 56 18 60 44 "CR2"
    foreach ($pp in @(@(33,26),@(35,30),@(33,34),@(36,38),@(63,26),@(61,30),@(63,34),@(60,38))) {
        $grid = Grid-Set $grid $pp[0] $pp[1] "EA2"
    }
    # 口鼻部（奶油）
    $grid = Grid-Ellipse $grid 48 56 13 9 "CRM"
    # 鼻子（3 层立体 + 高光）
    $grid = Grid-Fill $grid 44 50 52 55 "NS"
    $grid = Grid-Fill $grid 45 51 51 53 "NS1"
    $grid = Grid-Set $grid 46 52 "NS2"; $grid = Grid-Set $grid 50 52 "NS2"
    $grid = Grid-Set $grid 47 51 "NS3"
    $grid = Grid-Set $grid 46 50 "W"; $grid = Grid-Set $grid 47 50 "W"   # 泪滴高光
    # 眼睛
    if ($eye -eq "closed") {
        $grid = Grid-Fill $grid 37 44 43 44 "NS"
        $grid = Grid-Fill $grid 53 44 59 44 "NS"
    } else {
        $grid = Grid-Ellipse $grid 40 43 6 6 "NS"
        $grid = Grid-Ellipse $grid 56 43 6 6 "NS"
        $grid = Grid-Ellipse $grid 40 44 4 4 "CR1"
        $grid = Grid-Ellipse $grid 56 44 4 4 "CR1"
        $grid = Grid-Set $grid 38 42 "W"; $grid = Grid-Set $grid 54 42 "W"
        $grid = Grid-Set $grid 41 45 "W"; $grid = Grid-Set $grid 57 45 "W"
    }
    # 眉毛
    $grid = Grid-Fill $grid 34 40 43 40 "CR2"
    $grid = Grid-Fill $grid 53 40 62 40 "CR2"
    # 腮红
    $grid = Draw-Blush $grid 31 52 "R" 5
    $grid = Draw-Blush $grid 60 52 "R" 5
    # W 嘴 + 舌头
    if ($mouthMode -eq "open") {
        $grid = Grid-Set $grid 44 59 "NS"; $grid = Grid-Set $grid 47 58 "NS"; $grid = Grid-Set $grid 50 59 "NS"
        $grid = Grid-Set $grid 43 58 "NS"; $grid = Grid-Set $grid 52 58 "NS"
        $grid = Grid-Fill $grid 45 60 51 63 "TG"
        $grid = Grid-Fill $grid 47 61 49 62 "TG2"
    } else {
        $grid = Grid-Set $grid 44 59 "NS"; $grid = Grid-Set $grid 47 58 "NS"; $grid = Grid-Set $grid 50 59 "NS"
        $grid = Grid-Set $grid 43 57 "NS"; $grid = Grid-Set $grid 52 57 "NS"
    }
    return $grid
}

# ---------------- 姿势（act1/act2） ----------------

function Draw-Pose([string]$charId, [string]$pose, [int]$frame) {
    $grid = New-Grid
    $bob = @(0, 1, 2, 1)[$frame]

    switch ("$charId`_$pose") {
        "boy_act1" { # 举哑铃：双臂上举 + 杠铃上下
            $lift = @(0, 2, 2, 0)[$frame]
            $grid = Draw-Boy $grid "closed" "o" 1
            # 手臂上举
            $grid = Grid-Fill $grid 26 26 30 44 "C"
            $grid = Grid-Fill $grid 66 26 70 44 "C"
            $grid = Grid-Fill $grid 27 24 29 27 "S"
            $grid = Grid-Fill $grid 67 24 69 27 "S"
            # 杠铃
            $yy = 18 - $lift
            $grid = Grid-Fill $grid 24 20 72 22 "NS"
            $grid = Grid-Fill $grid 20 $yy 26 ($yy + 3) "NS"
            $grid = Grid-Fill $grid 70 $yy 76 ($yy + 3) "NS"
            $grid = Grid-Set $grid 22 $yy "S3"; $grid = Grid-Set $grid 74 $yy "S3"
            return (Grid-To-Bmp $grid)
        }
        "boy_act2" { # 办公：办公桌 + 显示器
            $bob2 = @(0, 0, 1, 1)[$frame]
            $grid = Draw-Boy $grid "open" "smile" 0
            # 桌面（遮挡下半身）
            $grid = Grid-Fill $grid 18 84 78 90 "D"
            $grid = Grid-Fill $grid 18 90 78 91 "C4"
            # 显示器
            $grid = Grid-Fill $grid 20 66 34 84 "NS"
            $grid = Grid-Fill $grid 22 68 32 82 "C9"
            $grid = Grid-Fill $grid 26 84 28 87 "NS"
            $grid = Grid-Fill $grid 22 87 34 89 "NS"
            # 屏幕闪烁
            if ($frame % 2 -eq 0) { $grid = Grid-Fill $grid 26 74 28 76 "W" }
            return (Grid-To-Bmp $grid)
        }
        "girl_act1" { # 跳绳
            $bounce = @(0, -2, -2, 0)[$frame]
            $g2 = New-Grid
            $g2 = Grid-DrawRowsOffset $g2 (Draw-GirlGrid $g2 "happy" "open" 2) 0 $bounce
            # 跳绳圆环（旋转）
            for ($i = 0; $i -lt 14; $i++) {
                $ang = (90 + $i * 26 + $frame * 26) * [Math]::PI / 180
                $rx = [int][Math]::Round(48 + 34 * [Math]::Cos($ang))
                $ry = [int][Math]::Round(52 + 34 * [Math]::Sin($ang))
                if ($ry -ge 0 -and $ry -lt 96 -and $rx -ge 0 -and $rx -lt 96) { $g2 = Grid-Set $g2 $rx $ry "BE" }
            }
            return (Grid-To-Bmp $g2)
        }
        "girl_act2" { # 唱歌：音符飘起
            $noteY = 34 - $frame * 5
            $grid = Draw-Girl $grid "shy" "open" 3
            # 音符
            $grid = Grid-Fill $grid 66 ($noteY + 0) 70 ($noteY + 3) "GP"
            $grid = Grid-Fill $grid 70 ($noteY - 2) 71 ($noteY + 0) "GP"
            $grid = Grid-Fill $grid 58 ($noteY - 8) 61 ($noteY - 5) "GE2"
            $grid = Grid-Fill $grid 61 ($noteY - 10) 62 ($noteY - 8) "GE2"
            $grid = Grid-Set $grid 68 ($noteY + 1) "W"
            $grid = Grid-Set $grid 60 ($noteY - 7) "W"
            return (Grid-To-Bmp $grid)
        }
        "chick_act1" { # 吃玉米
            $peck = @(0, 2, 2, 0)[$frame]
            $grid = Draw-Chick $grid "open" $peck "closed"
            # 玉米棒
            $grid = Grid-Fill $grid 38 84 58 88 "J"
            $kernels = @(8, 6, 4, 4)[$frame]
            for ($i = 0; $i -lt $kernels; $i++) { $grid = Grid-Set $grid (40 + $i) 83 "T"; $grid = Grid-Set $grid (40 + $i) 84 "T" }
            $grid = Grid-Set $grid 36 86 "J"; $grid = Grid-Set $grid 60 86 "J"
            return (Grid-To-Bmp $grid)
        }
        "chick_act2" { # 太阳鸣叫
            $openBeak = @(1, 1, 0, 0)[$frame]
            $grid = Draw-Chick $grid "open" 0 $(if ($openBeak -eq 1) { "open" } else { "closed" })
            # 太阳 + 光芒
            $grid = Grid-Fill $grid 72 18 82 28 "T"
            $grid = Grid-Fill $grid 74 20 80 26 "O"
            if ($frame % 2 -eq 0) {
                $grid = Grid-Set $grid 70 23 "T"; $grid = Grid-Set $grid 84 23 "T"
                $grid = Grid-Set $grid 77 16 "T"; $grid = Grid-Set $grid 77 30 "T"
            }
            return (Grid-To-Bmp $grid)
        }
        "puppy_act1" { # 啃骨头
            $boneShift = @(0, 2, -2, 0)[$frame]
            $grid = Draw-Puppy $grid "happy" "w"
            # 骨头（嘴边）
            $grid = Grid-Fill $grid (40 + $boneShift) 56 (58 + $boneShift) 59 "W"
            $grid = Grid-Fill $grid (38 + $boneShift) 55 (40 + $boneShift) 60 "W"
            $grid = Grid-Fill $grid (58 + $boneShift) 55 (60 + $boneShift) 60 "W"
            # 摇尾（残影增强）
            if ($frame % 2 -eq 0) { $grid = Grid-Ellipse $grid 74 64 5 4 "CR3" } else { $grid = Grid-Ellipse $grid 77 62 5 4 "CR3" }
            return (Grid-To-Bmp $grid)
        }
        "puppy_act2" { # 追球
            $crouch = @(0, 1, 0, 0)[$frame]
            $ballY = @(82, 70, 76, 82)[$frame]
            $g2 = New-Grid
            $g2 = Grid-DrawRowsOffset $g2 (Draw-PuppyGrid $g2 "happy" "open") 0 $crouch
            # 球
            $grid2 = Grid-Ellipse $g2 66 $ballY 5 5 "C9"
            $grid2 = Grid-Ellipse $g2 66 ($ballY + 1) 4 3 "EI2"
            $grid2 = Grid-Set $g2 64 ($ballY - 1) "W"
            # 球残影
            $grid2 = Grid-Ellipse $g2 60 ($ballY + 4) 3 3 "C9"
            return (Grid-To-Bmp $grid2)
        }
        "kitty_act1" { # 玩毛线
            $ballX = @(62, 68, 74, 68)[$frame]
            $grid = Draw-Kitty $grid "happy" "normal"
            # 毛线球
            $grid = Grid-Fill $grid $ballX 82 ($ballX + 6) 88 "P"
            $grid = Grid-Fill $grid ($ballX + 1) 83 ($ballX + 5) 87 "BE"
            $grid = Grid-Set $grid ($ballX + 2) 84 "W"; $grid = Grid-Set $grid ($ballX + 4) 86 "W"
            # 毛线
            if ($frame -eq 1 -or $frame -eq 2) {
                $grid = Grid-Set $grid 50 80 "P"; $grid = Grid-Set $grid 54 78 "P"; $grid = Grid-Set $grid 58 76 "P"
                $grid = Grid-Set $grid 46 84 "P"; $grid = Grid-Set $grid 44 88 "P"
            }
            # 拨爪
            if ($frame -eq 1 -or $frame -eq 2) { $grid = Grid-Fill $grid 46 82 48 84 "F1"; $grid = Grid-Fill $grid 47 84 47 86 "PAD" }
            return (Grid-To-Bmp $grid)
        }
        "kitty_act2" { # 打盹（蜷缩）
            $grid = Grid-Ellipse $grid 48 76 24 18 "F1"
            $grid = Grid-Ellipse $grid 48 82 20 12 "F2"
            $grid = Grid-Ellipse $grid 48 70 22 10 "BR2"
            # 蜷曲尾巴
            $grid = Grid-Ellipse $grid 62 76 8 6 "BR1"
            $grid = Grid-Ellipse $grid 64 74 6 4 "BR2"
            # 头（闭眼）
            $grid = Grid-Ellipse $grid 48 44 22 18 "F1"
            $grid = Grid-Ellipse $grid 48 47 19 12 "F2"
            $grid = Grid-Tri $grid 30 24 42 20 40 36 "F1"
            $grid = Grid-Tri $grid 66 24 54 20 56 36 "F1"
            $grid = Grid-Fill $grid 33 44 43 44 "NS"
            $grid = Grid-Fill $grid 53 44 63 44 "NS"
            $grid = Grid-Tri $grid 46 51 50 51 48 53 "PAD2"
            # Zzz 飘起
            $zY = 26 - $frame * 5
            if ($frame -ge 1) { $grid = Grid-Fill $grid 66 $zY 70 ($zY + 3) "W" }
            if ($frame -ge 2) { $grid = Grid-Fill $grid 73 ($zY - 6) 77 ($zY - 3) "W" }
            return (Grid-To-Bmp $grid)
        }
    }
    return (Grid-To-Bmp $grid)
}

# 辅助：把网格内容整体偏移复制到新网格
function Grid-DrawRowsOffset($target, $srcGrid, [int]$offX, [int]$offY) {
    for ($y = 0; $y -lt $GSIZE; $y++) {
        $row = $srcGrid[$y]
        for ($x = 0; $x -lt $GSIZE; $x++) {
            $ch = $row[$x]
            if ($ch -ne ".") { $target = Grid-Set $target ($x + $offX) ($y + $offY) $ch }
        }
    }
    return $target
}

function Draw-GirlGrid($grid, $eye, $mouth, $blush) { return (Draw-Girl $grid $eye $mouth $blush) }
function Draw-PuppyGrid($grid, $eye, $mouth) { return (Draw-Puppy $grid $eye $mouth) }

# ---------------- 标准动画帧 ----------------

function Draw-Frame([string]$charId, [string]$anim, [int]$frame) {
    $grid = New-Grid
    $bob = @(0, 1, 2, 1)[$frame]
    $eye = if ($anim -eq "idle" -and $frame -eq 3) { "closed" } else { "open" }

    switch ($charId) {
        "boy" {
            $grid = Draw-Boy $grid $eye $(if ($anim -eq "happy") { "open" } elseif ($anim -eq "touch") { "o" } else { "smile" }) $(if ($anim -eq "touch") { 2 } elseif ($anim -eq "happy") { 2 } else { 1 })
        }
        "girl" {
            $grid = Draw-Girl $grid $(if ($anim -eq "touch") { "shy" } elseif ($anim -eq "happy") { "open" } else { $eye }) $(if ($anim -eq "happy") { "open" } elseif ($anim -eq "touch") { "o" } else { "smile" }) $(if ($anim -eq "touch") { 3 } else { 2 })
        }
        "chick" {
            $grid = Draw-Chick $grid $(if ($anim -eq "sleep" -or ($anim -eq "idle" -and $frame -eq 3)) { "closed" } else { "open" }) 0 "closed"
        }
        "kitty" {
            $grid = Draw-Kitty $grid $(if ($anim -eq "sleep" -or ($anim -eq "idle" -and $frame -eq 3)) { "closed" } else { "open" }) "normal"
        }
        "puppy" {
            $grid = Draw-Puppy $grid $(if ($anim -eq "sleep" -or ($anim -eq "idle" -and $frame -eq 3)) { "closed" } else { "open" }) "w"
        }
    }
    # 动画位移
    $offY = switch ($anim) {
        "idle" { $bob }
        "happy" { @(0, -3, -4, -3)[$frame] }
        "touch" { @(0, 1, 1, 0)[$frame] }
        "sleep" { $frame }
        default { 0 }
    }
    $g2 = New-Grid
    $g2 = Grid-DrawRowsOffset $g2 $grid 0 $offY
    # 特效
    if ($anim -eq "happy" -and $frame -ge 1) {
        $hy = 26 - $frame * 6
        $g2 = Grid-Set $g2 74 $hy "R"; $g2 = Grid-Set $g2 72 ($hy + 2) "R"; $g2 = Grid-Set $g2 76 ($hy + 2) "R"; $g2 = Grid-Set $g2 74 ($hy + 4) "R"
        $g2 = Grid-Set $g2 74 ($hy + 2) "W"
    }
    if ($anim -eq "happy" -and $frame -ge 2) {
        $g2 = Grid-Set $g2 18 24 "T"; $g2 = Grid-Set $g2 20 26 "T"
    }
    if ($anim -eq "sleep" -and $frame -ge 1) {
        $zY = 20 - $frame * 6
        $g2 = Grid-Fill $g2 68 $zY 72 ($zY + 3) "W"
    }
    if ($anim -eq "touch" -and $frame -ge 2) {
        $g2 = Grid-Set $g2 76 30 "R"; $g2 = Grid-Set $g2 74 32 "R"; $g2 = Grid-Set $g2 78 32 "R"; $g2 = Grid-Set $g2 76 34 "R"
    }
    return (Grid-To-Bmp $g2)
}

# ---------------- 换装图层（96×96，无描边） ----------------

function Draw-Headwear($grid, [string]$item) {
    switch ($item) {
        "hair1" { # 兔子耳朵（白耳粉内）
            # 左耳
            $grid = Grid-Ellipse $grid 35 14 6 12 "W"
            $grid = Grid-Ellipse $grid 35 16 3 8 "PAD"
            # 右耳
            $grid = Grid-Ellipse $grid 61 14 6 12 "W"
            $grid = Grid-Ellipse $grid 61 16 3 8 "PAD"
        }
        "hair2" { # 贝雷帽（紫 + 金球）
            $grid = Grid-Ellipse $grid 48 25 23 10 "Z"
            $grid = Grid-Ellipse $grid 48 22 19 7 "ZL"
            # 帽檐
            $grid = Grid-Fill $grid 26 28 70 31 "Z"
            $grid = Grid-Fill $grid 26 31 70 32 "N"
            # 顶球
            $grid = Grid-Ellipse $grid 48 13 4 4 "T"
            $grid = Grid-Set $grid 47 12 "W"
        }
        "hair3" { # 狐狸耳朵（橙耳深尖）
            $grid = Grid-Tri $grid 30 10 42 6 40 32 "FX"
            $grid = Grid-Tri $grid 66 10 54 6 56 32 "FX"
            $grid = Grid-Tri $grid 33 14 40 12 38 26 "FX2"
            $grid = Grid-Tri $grid 63 14 56 12 58 26 "FX2"
            # 耳尖深色
            $grid = Grid-Tri $grid 31 9 39 7 37 13 "N"
            $grid = Grid-Tri $grid 65 9 57 7 59 13 "N"
        }
    }
    return $grid
}

function Draw-Outfit($grid, [string]$item) {
    switch ($item) {
        "clothes1" { # 蓝色衣服
            $grid = Grid-Ellipse $grid 48 76 20 15 "CB"
            $grid = Grid-Ellipse $grid 48 82 17 9 "CB2"
            $grid = Grid-Ellipse $grid 48 70 15 7 "CB3"
            $grid = Grid-Fill $grid 43 64 53 68 "W"
            $grid = Grid-Set $grid 44 74 "CB2"; $grid = Grid-Set $grid 52 74 "CB2"
        }
        "clothes2" { # 黄色衣服
            $grid = Grid-Ellipse $grid 48 76 20 15 "CY"
            $grid = Grid-Ellipse $grid 48 82 17 9 "CY2"
            $grid = Grid-Ellipse $grid 48 70 15 7 "CY3"
            $grid = Grid-Fill $grid 43 64 53 68 "W"
            $grid = Grid-Set $grid 44 74 "CY2"; $grid = Grid-Set $grid 52 74 "CY2"
        }
        "clothes3" { # 绿色衣服
            $grid = Grid-Ellipse $grid 48 76 20 15 "CG"
            $grid = Grid-Ellipse $grid 48 82 17 9 "CG2"
            $grid = Grid-Ellipse $grid 48 70 15 7 "CG3"
            $grid = Grid-Fill $grid 43 64 53 68 "W"
            $grid = Grid-Set $grid 44 74 "CG2"; $grid = Grid-Set $grid 52 74 "CG2"
        }
    }
    return $grid
}

function Draw-Prop($grid, [string]$item) {
    switch ($item) {
        "accessory1" { # 耳机
            $grid = Grid-Fill $grid 24 16 72 18 "Z"
            $grid = Grid-Fill $grid 22 16 26 30 "C9"
            $grid = Grid-Fill $grid 70 16 74 30 "C9"
            $grid = Grid-Set $grid 24 24 "NS"; $grid = Grid-Set $grid 72 24 "NS"
        }
        "accessory2" { # 爱心
            $grid = Grid-Set $grid 76 20 "R"; $grid = Grid-Set $grid 74 22 "R"; $grid = Grid-Set $grid 78 22 "R"; $grid = Grid-Set $grid 76 24 "R"
            $grid = Grid-Set $grid 76 22 "W"
        }
        "accessory3" { # 魔法棒
            $grid = Grid-Fill $grid 76 30 78 52 "Z"
            $grid = Grid-Set $grid 77 28 "T"; $grid = Grid-Set $grid 75 30 "T"; $grid = Grid-Set $grid 79 30 "T"; $grid = Grid-Set $grid 77 32 "T"
            $grid = Grid-Set $grid 77 30 "W"
        }
    }
    return $grid
}

function Draw-CharacterWithLayers([string]$charId, [string]$hair, [string]$clothes, [string]$accessory) {
    $grid = New-Grid
    switch ($charId) {
        "boy" { $grid = Draw-Boy $grid "open" "smile" 1 }
        "girl" { $grid = Draw-Girl $grid "open" "smile" 2 }
        "chick" { $grid = Draw-Chick $grid "open" 0 "closed" }
        "kitty" { $grid = Draw-Kitty $grid "open" "normal" }
        "puppy" { $grid = Draw-Puppy $grid "open" "w" }
    }
    $grid = Draw-Headwear $grid $hair
    $grid = Draw-Outfit $grid $clothes
    $grid = Draw-Prop $grid $accessory
    return (Grid-To-Bmp $grid)
}

# ---------------- 生成全部素材 ----------------

Write-Host "生成高清像素素材（96×96 ×3 = 288px）..."
foreach ($id in @("boy", "girl", "chick", "puppy", "kitty")) {
    $bmp = Draw-CharacterWithLayers $id "hair1" "clothes1" "accessory1"
    Save-Bitmap $bmp (Join-Path $OutRoot "character\$id\base.png")
}
foreach ($item in @("hair1", "hair2", "hair3")) {
    $grid = New-Grid; $grid = Draw-Headwear $grid $item
    Save-Bitmap (Render-Grid $grid) (Join-Path $OutRoot "character\hair\$item.png")
}
foreach ($item in @("clothes1", "clothes2", "clothes3")) {
    $grid = New-Grid; $grid = Draw-Outfit $grid $item
    Save-Bitmap (Render-Grid $grid) (Join-Path $OutRoot "character\clothes\$item.png")
}
foreach ($item in @("accessory1", "accessory2", "accessory3")) {
    $grid = New-Grid; $grid = Draw-Prop $grid $item
    Save-Bitmap (Render-Grid $grid) (Join-Path $OutRoot "character\accessory\$item.png")
}
Save-Bitmap (Draw-CharacterWithLayers "boy" "hair1" "clothes1" "accessory1") (Join-Path $OutRoot "character\avatar_default.png")
Write-Host "  图层与默认头像完成"

foreach ($id in @("boy", "girl", "chick", "puppy", "kitty")) {
    foreach ($anim in @("idle", "happy", "sleep", "touch")) {
        $frames = if ($anim -eq "sleep") { 3 } else { 4 }
        for ($i = 0; $i -lt $frames; $i++) {
            Save-Bitmap (Draw-Frame $id $anim $i) (Join-Path $OutRoot "animation\$id\$anim\00$($i + 1).png")
        }
    }
    foreach ($pose in @("act1", "act2")) {
        for ($i = 0; $i -lt 4; $i++) {
            Save-Bitmap (Draw-Pose $id $pose $i) (Join-Path $OutRoot "animation\$id\$pose\00$($i + 1).png")
        }
    }
    Write-Host "  $id : 全部动画完成"
}

Write-Host "完成！素材输出到: $OutRoot"
$pngCount = (Get-ChildItem $OutRoot -Recurse -Filter "*.png").Count
Write-Host "  共 $pngCount 个 PNG"
