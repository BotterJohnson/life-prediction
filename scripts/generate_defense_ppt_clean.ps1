param(
    [string]$RepoRoot = "E:\desktop\life-prediction-mics"
)

$ErrorActionPreference = "Stop"

# 生成一套科技感简约答辩 PPT
# 约束：
# 1. 冷色调、极简线条、卡片式布局、留白充足
# 2. 不展示系统运行截图，不展示数据分析结果和模型优化页
# 3. 内容结构参考毕业答辩常见结构：封面、目录、章节页、内容页、数据可视化页、时间轴页、总结页、结束页

function Get-RgbValue {
    param([string]$Hex)
    $clean = $Hex.TrimStart("#")
    $r = [Convert]::ToInt32($clean.Substring(0, 2), 16)
    $g = [Convert]::ToInt32($clean.Substring(2, 2), 16)
    $b = [Convert]::ToInt32($clean.Substring(4, 2), 16)
    return [int]($r + 256 * $g + 65536 * $b)
}

function Set-ShapeFill {
    param(
        $Shape,
        [string]$FillColor,
        [double]$Transparency = 0
    )
    $Shape.Fill.Visible = -1
    $Shape.Fill.Solid()
    $Shape.Fill.ForeColor.RGB = Get-RgbValue $FillColor
    $Shape.Fill.Transparency = $Transparency
}

function Set-ShapeLine {
    param(
        $Shape,
        [string]$LineColor = $null,
        [single]$Weight = 1.0,
        [double]$Transparency = 0
    )
    if ([string]::IsNullOrWhiteSpace($LineColor)) {
        $Shape.Line.Visible = 0
        return
    }
    $Shape.Line.Visible = -1
    $Shape.Line.ForeColor.RGB = Get-RgbValue $LineColor
    $Shape.Line.Weight = $Weight
    $Shape.Line.Transparency = $Transparency
}

function Add-Rect {
    param(
        $Slide,
        [double]$Left,
        [double]$Top,
        [double]$Width,
        [double]$Height,
        [string]$FillColor,
        [string]$LineColor = $null,
        [double]$FillTransparency = 0,
        [double]$LineTransparency = 0
    )
    $shape = $Slide.Shapes.AddShape(1, $Left, $Top, $Width, $Height)
    Set-ShapeFill -Shape $shape -FillColor $FillColor -Transparency $FillTransparency
    Set-ShapeLine -Shape $shape -LineColor $LineColor -Transparency $LineTransparency
    return $shape
}

function Add-RoundedRect {
    param(
        $Slide,
        [double]$Left,
        [double]$Top,
        [double]$Width,
        [double]$Height,
        [string]$FillColor,
        [string]$LineColor = $null,
        [double]$FillTransparency = 0,
        [double]$LineTransparency = 0
    )
    $shape = $Slide.Shapes.AddShape(5, $Left, $Top, $Width, $Height)
    $shape.Adjustments.Item(1) = 0.14
    Set-ShapeFill -Shape $shape -FillColor $FillColor -Transparency $FillTransparency
    Set-ShapeLine -Shape $shape -LineColor $LineColor -Transparency $LineTransparency
    return $shape
}

function Add-Circle {
    param(
        $Slide,
        [double]$Left,
        [double]$Top,
        [double]$Size,
        [string]$FillColor,
        [string]$LineColor = $null,
        [double]$FillTransparency = 0,
        [double]$LineTransparency = 0
    )
    $shape = $Slide.Shapes.AddShape(9, $Left, $Top, $Size, $Size)
    Set-ShapeFill -Shape $shape -FillColor $FillColor -Transparency $FillTransparency
    Set-ShapeLine -Shape $shape -LineColor $LineColor -Transparency $LineTransparency
    return $shape
}

function Add-Line {
    param(
        $Slide,
        [double]$X1,
        [double]$Y1,
        [double]$X2,
        [double]$Y2,
        [string]$Color,
        [single]$Weight = 1.0,
        [double]$Transparency = 0
    )
    $line = $Slide.Shapes.AddLine($X1, $Y1, $X2, $Y2)
    $line.Line.ForeColor.RGB = Get-RgbValue $Color
    $line.Line.Weight = $Weight
    $line.Line.Transparency = $Transparency
    return $line
}

function Add-Text {
    param(
        $Slide,
        [string]$Text,
        [double]$Left,
        [double]$Top,
        [double]$Width,
        [double]$Height,
        [int]$FontSize = 18,
        [string]$FontColor = "0F172A",
        [string]$FontName = "Microsoft YaHei",
        [switch]$Bold,
        [switch]$Italic,
        [int]$Align = 1,
        [double]$MarginLeft = 3,
        [double]$MarginRight = 3,
        [double]$MarginTop = 2,
        [double]$MarginBottom = 2
    )
    $safeLeft = [Math]::Max([double]$Left, 0)
    $safeTop = [Math]::Max([double]$Top, 0)
    $safeWidth = [Math]::Max([double]$Width, 12)
    $safeHeight = [Math]::Max([double]$Height, 12)
    $box = $Slide.Shapes.AddTextbox(1, $safeLeft, $safeTop, $safeWidth, $safeHeight)
    $box.TextFrame.MarginLeft = $MarginLeft
    $box.TextFrame.MarginRight = $MarginRight
    $box.TextFrame.MarginTop = $MarginTop
    $box.TextFrame.MarginBottom = $MarginBottom
    $box.TextFrame.WordWrap = -1
    $box.TextFrame.TextRange.Text = $Text
    $box.TextFrame.TextRange.Font.Name = $FontName
    $box.TextFrame.TextRange.Font.NameFarEast = $FontName
    $box.TextFrame.TextRange.Font.Size = $FontSize
    $box.TextFrame.TextRange.Font.Color.RGB = Get-RgbValue $FontColor
    $box.TextFrame.TextRange.Font.Bold = $(if ($Bold) { -1 } else { 0 })
    $box.TextFrame.TextRange.Font.Italic = $(if ($Italic) { -1 } else { 0 })
    $box.TextFrame.TextRange.ParagraphFormat.Alignment = $Align
    return $box
}

function Add-Chip {
    param(
        $Slide,
        [string]$Text,
        [double]$Left,
        [double]$Top,
        [double]$Width,
        [string]$FillColor,
        [string]$TextColor
    )
    Add-RoundedRect -Slide $Slide -Left $Left -Top $Top -Width $Width -Height 24 -FillColor $FillColor -LineColor $FillColor | Out-Null
    Add-Text -Slide $Slide -Text $Text -Left ($Left + 8) -Top ($Top + 4) -Width ($Width - 16) -Height 14 -FontSize 10 -FontColor $TextColor -Bold | Out-Null
}

function Add-Card {
    param(
        $Slide,
        [double]$Left,
        [double]$Top,
        [double]$Width,
        [double]$Height,
        [string]$Title,
        [string]$Text,
        [string]$AccentColor = "2563EB",
        [string]$CardColor = "FFFFFF",
        [string]$BorderColor = "DCE7F5",
        [string]$TitleColor = "0F172A",
        [string]$TextColor = "475569"
    )
    Add-RoundedRect -Slide $Slide -Left $Left -Top $Top -Width $Width -Height $Height -FillColor $CardColor -LineColor $BorderColor | Out-Null
    Add-Line -Slide $Slide -X1 ($Left + 18) -Y1 ($Top + 24) -X2 ($Left + 62) -Y2 ($Top + 24) -Color $AccentColor -Weight 2.2 | Out-Null
    Add-Text -Slide $Slide -Text $Title -Left ($Left + 18) -Top ($Top + 34) -Width ($Width - 36) -Height 20 -FontSize 15 -FontColor $TitleColor -Bold | Out-Null
    Add-Text -Slide $Slide -Text $Text -Left ($Left + 18) -Top ($Top + 62) -Width ($Width - 36) -Height ($Height - 76) -FontSize 11 -FontColor $TextColor | Out-Null
}

function Add-TitleBlock {
    param(
        $Slide,
        [string]$IndexText,
        [string]$Title,
        [string]$Subtitle = "",
        [switch]$Dark
    )
    $chipFill = if ($Dark) { "0F2D52" } else { "E6F0FF" }
    $chipText = if ($Dark) { "8DD7FF" } else { "2563EB" }
    $titleColor = if ($Dark) { "F8FBFF" } else { "0F172A" }
    $subColor = if ($Dark) { "9DB0C7" } else { "64748B" }
    Add-Chip -Slide $Slide -Text $IndexText -Left 42 -Top 28 -Width 56 -FillColor $chipFill -TextColor $chipText
    Add-Text -Slide $Slide -Text $Title -Left 42 -Top 64 -Width 620 -Height 30 -FontSize 26 -FontColor $titleColor -Bold | Out-Null
    if ($Subtitle) {
        Add-Text -Slide $Slide -Text $Subtitle -Left 42 -Top 96 -Width 780 -Height 20 -FontSize 10 -FontColor $subColor | Out-Null
    }
    Add-Line -Slide $Slide -X1 42 -Y1 126 -X2 918 -Y2 126 -Color $(if ($Dark) { "203754" } else { "D6E2F0" }) -Weight 1 -Transparency 0.15 | Out-Null
}

function Add-Footer {
    param(
        $Slide,
        [int]$PageNo,
        [switch]$Dark
    )
    Add-Line -Slide $Slide -X1 42 -Y1 515 -X2 918 -Y2 515 -Color $(if ($Dark) { "21364F" } else { "D6E2F0" }) -Weight 1 -Transparency 0.2 | Out-Null
    Add-Text -Slide $Slide -Text "基于 Java 的寿命预测系统设计与实现" -Left 42 -Top 518 -Width 280 -Height 12 -FontSize 8 -FontColor $(if ($Dark) { "88A0BC" } else { "64748B" }) | Out-Null
    Add-Text -Slide $Slide -Text ("{0:d2}" -f $PageNo) -Left 882 -Top 516 -Width 34 -Height 14 -FontSize 9 -FontColor $(if ($Dark) { "88A0BC" } else { "64748B" }) -Bold -Align 3 | Out-Null
}

function Add-LightDecor {
    param($Slide)
    Add-Line -Slide $Slide -X1 748 -Y1 48 -X2 910 -Y2 48 -Color "BFD3E8" -Weight 1 -Transparency 0.25 | Out-Null
    Add-Line -Slide $Slide -X1 870 -Y1 48 -X2 910 -Y2 88 -Color "BFD3E8" -Weight 1 -Transparency 0.25 | Out-Null
    Add-Line -Slide $Slide -X1 812 -Y1 106 -X2 910 -Y2 106 -Color "BFD3E8" -Weight 1 -Transparency 0.25 | Out-Null
    Add-Circle -Slide $Slide -Left 742 -Top 42 -Size 12 -FillColor "F7FAFD" -LineColor "7DD3FC" | Out-Null
    Add-Circle -Slide $Slide -Left 864 -Top 42 -Size 12 -FillColor "F7FAFD" -LineColor "7DD3FC" | Out-Null
    Add-Circle -Slide $Slide -Left 904 -Top 42 -Size 12 -FillColor "7DD3FC" -LineColor "7DD3FC" | Out-Null
    Add-Circle -Slide $Slide -Left 904 -Top 82 -Size 12 -FillColor "F7FAFD" -LineColor "7DD3FC" | Out-Null
    Add-Circle -Slide $Slide -Left 806 -Top 100 -Size 12 -FillColor "F7FAFD" -LineColor "7DD3FC" | Out-Null
    Add-Circle -Slide $Slide -Left 904 -Top 100 -Size 12 -FillColor "F7FAFD" -LineColor "7DD3FC" | Out-Null
}

function Add-DarkDecor {
    param($Slide)
    Add-Line -Slide $Slide -X1 690 -Y1 72 -X2 900 -Y2 72 -Color "2E4B72" -Weight 1 -Transparency 0.2 | Out-Null
    Add-Line -Slide $Slide -X1 760 -Y1 72 -X2 850 -Y2 150 -Color "2E4B72" -Weight 1 -Transparency 0.2 | Out-Null
    Add-Line -Slide $Slide -X1 850 -Y1 150 -X2 914 -Y2 150 -Color "2E4B72" -Weight 1 -Transparency 0.2 | Out-Null
    Add-Line -Slide $Slide -X1 770 -Y1 218 -X2 914 -Y2 218 -Color "2E4B72" -Weight 1 -Transparency 0.2 | Out-Null
    Add-Circle -Slide $Slide -Left 684 -Top 66 -Size 12 -FillColor "0A1628" -LineColor "69D2FF" | Out-Null
    Add-Circle -Slide $Slide -Left 754 -Top 66 -Size 12 -FillColor "0A1628" -LineColor "69D2FF" | Out-Null
    Add-Circle -Slide $Slide -Left 844 -Top 144 -Size 12 -FillColor "69D2FF" -LineColor "69D2FF" | Out-Null
    Add-Circle -Slide $Slide -Left 908 -Top 144 -Size 12 -FillColor "0A1628" -LineColor "69D2FF" | Out-Null
    Add-Circle -Slide $Slide -Left 764 -Top 212 -Size 12 -FillColor "0A1628" -LineColor "69D2FF" | Out-Null
    Add-Circle -Slide $Slide -Left 908 -Top 212 -Size 12 -FillColor "0A1628" -LineColor "69D2FF" | Out-Null
}

function New-Slide {
    param(
        $Presentation,
        [int]$Index,
        [string]$BackgroundColor
    )
    $slide = $Presentation.Slides.Add($Index, 12)
    $slide.FollowMasterBackground = 0
    $slide.Background.Fill.Solid()
    $slide.Background.Fill.ForeColor.RGB = Get-RgbValue $BackgroundColor
    return $slide
}

$assetDir = Join-Path $RepoRoot "docs\答辩PPT素材\论文图片"
$outputPath = Join-Path $RepoRoot "docs\答辩PPT素材\基于Java的寿命预测系统-答辩最终版-极简科技版.pptx"
$logoPath = Join-Path $assetDir "image1.jpeg"
$featureMap = Join-Path $assetDir "image5.png"
$architecture = Join-Path $assetDir "image6.png"
$erDiagram = Join-Path $assetDir "image16.png"

if (Test-Path $outputPath) {
    Remove-Item -Force $outputPath
}

$ppt = $null
$presentation = $null

try {
    $ppt = New-Object -ComObject PowerPoint.Application
    $ppt.Visible = -1
    $presentation = $ppt.Presentations.Add()
    $presentation.PageSetup.SlideWidth = 960
    $presentation.PageSetup.SlideHeight = 540

    # 1 封面
    $slide = New-Slide -Presentation $presentation -Index 1 -BackgroundColor "081321"
    Add-DarkDecor -Slide $slide
    Add-Chip -Slide $slide -Text "毕业设计答辩" -Left 42 -Top 42 -Width 96 -FillColor "0F2D52" -TextColor "8DD7FF"
    if (Test-Path $logoPath) {
        $slide.Shapes.AddPicture($logoPath, 0, -1, 780, 42, 126, 34) | Out-Null
    }
    Add-Text -Slide $slide -Text "基于 Java 的寿命预测系统`n设计与实现" -Left 42 -Top 118 -Width 430 -Height 94 -FontSize 30 -FontColor "F8FBFF" -Bold | Out-Null
    Add-Text -Slide $slide -Text "面向健康数据管理、分层寿命预测、AI 健康问答与后台治理的一体化平台" -Left 42 -Top 224 -Width 430 -Height 24 -FontSize 12 -FontColor "9DB0C7" | Out-Null
    Add-Line -Slide $slide -X1 42 -Y1 268 -X2 438 -Y2 268 -Color "24446B" -Weight 1 -Transparency 0.1 | Out-Null
    Add-Text -Slide $slide -Text "学院：人工智能与大数据学院`n专业班级：2022级数据科学与大数据技术07班`n学生姓名：郑海波`n学号：2211200528`n指导教师：张强 副教授`n答辩时间：2026年5月" -Left 42 -Top 290 -Width 320 -Height 110 -FontSize 11 -FontColor "D8E3EF" | Out-Null
    Add-RoundedRect -Slide $slide -Left 554 -Top 126 -Width 320 -Height 78 -FillColor "0D1E32" -LineColor "1F3856" | Out-Null
    Add-Text -Slide $slide -Text "技术关键词" -Left 578 -Top 144 -Width 110 -Height 18 -FontSize 14 -FontColor "8DD7FF" -Bold | Out-Null
    Add-Text -Slide $slide -Text "Spring Cloud Alibaba / Vue 3 / FastAPI / MySQL / Redis / Spring AI" -Left 578 -Top 170 -Width 272 -Height 24 -FontSize 10 -FontColor "D8E3EF" | Out-Null
    Add-RoundedRect -Slide $slide -Left 554 -Top 224 -Width 150 -Height 78 -FillColor "0D1E32" -LineColor "1F3856" | Out-Null
    Add-RoundedRect -Slide $slide -Left 724 -Top 224 -Width 150 -Height 78 -FillColor "0D1E32" -LineColor "1F3856" | Out-Null
    Add-RoundedRect -Slide $slide -Left 554 -Top 322 -Width 320 -Height 78 -FillColor "0D1E32" -LineColor "1F3856" | Out-Null
    Add-Text -Slide $slide -Text "微服务架构" -Left 576 -Top 250 -Width 102 -Height 18 -FontSize 14 -FontColor "F8FBFF" -Bold -Align 2 | Out-Null
    Add-Text -Slide $slide -Text "三层分工，职责清晰" -Left 576 -Top 270 -Width 102 -Height 16 -FontSize 9 -FontColor "9DB0C7" -Align 2 | Out-Null
    Add-Text -Slide $slide -Text "分层预测" -Left 746 -Top 250 -Width 102 -Height 18 -FontSize 14 -FontColor "F8FBFF" -Bold -Align 2 | Out-Null
    Add-Text -Slide $slide -Text "0-29 / 30-59 / 60+" -Left 746 -Top 270 -Width 102 -Height 16 -FontSize 9 -FontColor "9DB0C7" -Align 2 | Out-Null
    Add-Text -Slide $slide -Text "AI 健康助手" -Left 666 -Top 346 -Width 96 -Height 18 -FontSize 14 -FontColor "F8FBFF" -Bold -Align 2 | Out-Null
    Add-Text -Slide $slide -Text "基于真实用户健康数据进行解释性问答" -Left 600 -Top 368 -Width 220 -Height 16 -FontSize 9 -FontColor "9DB0C7" -Align 2 | Out-Null

    # 2 目录
    $slide = New-Slide -Presentation $presentation -Index 2 -BackgroundColor "F7FAFD"
    Add-LightDecor -Slide $slide
    Add-TitleBlock -Slide $slide -IndexText "目录" -Title "答辩内容结构" -Subtitle "整体采用章节页 + 内容页的清晰节奏，避免系统演示与结果堆叠"
    $toc = @(
        @{ N = "01"; T = "关键技术与研究概述"; S = "背景、意义、技术路线" },
        @{ N = "02"; T = "系统结构与设计"; S = "总体架构、模块设计、能力图谱" },
        @{ N = "03"; T = "核心实现与项目过程"; S = "预测逻辑、数据治理、实施时间轴" },
        @{ N = "04"; T = "总结与展望"; S = "成果凝练、后续优化方向" }
    )
    $x = 42
    foreach ($item in $toc) {
        Add-RoundedRect -Slide $slide -Left $x -Top 180 -Width 206 -Height 180 -FillColor "FFFFFF" -LineColor "DCE7F5" | Out-Null
        Add-Text -Slide $slide -Text $item.N -Left ($x + 18) -Top 200 -Width 52 -Height 30 -FontSize 26 -FontColor "D6E2F0" -Bold | Out-Null
        Add-Line -Slide $slide -X1 ($x + 18) -Y1 242 -X2 ($x + 56) -Y2 242 -Color "38BDF8" -Weight 2 | Out-Null
        Add-Text -Slide $slide -Text $item.T -Left ($x + 18) -Top 258 -Width 160 -Height 40 -FontSize 16 -FontColor "0F172A" -Bold | Out-Null
        Add-Text -Slide $slide -Text $item.S -Left ($x + 18) -Top 316 -Width 164 -Height 22 -FontSize 10 -FontColor "64748B" | Out-Null
        $x += 218
    }
    Add-Footer -Slide $slide -PageNo 2

    # 3 章节页
    $slide = New-Slide -Presentation $presentation -Index 3 -BackgroundColor "081321"
    Add-DarkDecor -Slide $slide
    Add-Text -Slide $slide -Text "01" -Left 58 -Top 164 -Width 120 -Height 72 -FontSize 56 -FontColor "1E3A5F" -Bold | Out-Null
    Add-Text -Slide $slide -Text "关键技术与研究概述" -Left 58 -Top 230 -Width 360 -Height 32 -FontSize 28 -FontColor "F8FBFF" -Bold | Out-Null
    Add-Text -Slide $slide -Text "从课题背景、研究意义和技术选型切入，说明本项目为什么做、如何做。" -Left 58 -Top 276 -Width 420 -Height 20 -FontSize 11 -FontColor "9DB0C7" | Out-Null
    Add-Footer -Slide $slide -PageNo 3 -Dark

    # 4 背景与意义
    $slide = New-Slide -Presentation $presentation -Index 4 -BackgroundColor "F7FAFD"
    Add-LightDecor -Slide $slide
    Add-TitleBlock -Slide $slide -IndexText "01" -Title "课题背景与研究意义" -Subtitle "聚焦老龄化趋势、精准健康管理与 Java 微服务工程落地"
    Add-Card -Slide $slide -Left 42 -Top 150 -Width 274 -Height 146 -Title "研究背景" -AccentColor "2563EB" -Text "全球人口老龄化趋势持续增强，健康中国战略推动健康服务从被动治疗走向主动管理。传统平均寿命统计面向群体，难以支撑个体化分析。" | Out-Null
    Add-Card -Slide $slide -Left 338 -Top 150 -Width 274 -Height 146 -Title "研究意义" -AccentColor "0EA5E9" -Text "本项目尝试将健康数据采集、寿命预测、健康计划与 AI 问答结合，为科研、健康管理和风险评估提供一套可工程落地的平台方案。" | Out-Null
    Add-Card -Slide $slide -Left 634 -Top 150 -Width 284 -Height 146 -Title "课题价值" -AccentColor "14B8A6" -Text "不仅验证了多语言异构架构在健康场景中的可行性，也为后续接入更多模型、更多数据源保留了扩展空间。" | Out-Null
    Add-RoundedRect -Slide $slide -Left 42 -Top 328 -Width 876 -Height 138 -FillColor "FFFFFF" -LineColor "DCE7F5" | Out-Null
    Add-Text -Slide $slide -Text "论文摘要中的核心结论" -Left 62 -Top 346 -Width 180 -Height 18 -FontSize 16 -FontColor "0F172A" -Bold | Out-Null
    Add-Text -Slide $slide -Text "系统采用前后端分离的 B/S 架构，后端以 Spring Cloud Alibaba 微服务体系为核心，结合 Python 预测服务承载机器学习模型推理，前端使用 Vue 3 + TypeScript 提供统一交互界面。论文结论指出：系统运行稳定，预测模型准确率良好，具备良好的安全性与可扩展性。" -Left 62 -Top 380 -Width 824 -Height 56 -FontSize 11 -FontColor "475569" | Out-Null
    Add-Footer -Slide $slide -PageNo 4

    # 5 关键技术
    $slide = New-Slide -Presentation $presentation -Index 5 -BackgroundColor "F7FAFD"
    Add-LightDecor -Slide $slide
    Add-TitleBlock -Slide $slide -IndexText "02" -Title "关键技术路线" -Subtitle "参考毕业答辩常规表达，突出关键栈而非系统运行页面"
    $techCards = @(
        @{ X = 42;  Y = 152; T = "Spring Cloud Alibaba"; C = "2563EB"; D = "实现服务注册、路由转发、配置治理与微服务协同。" },
        @{ X = 338; Y = 152; T = "Vue 3 + TypeScript"; C = "0EA5E9"; D = "完成前端工程化、组件化开发与交互层组织。" },
        @{ X = 634; Y = 152; T = "MySQL + Redis + Nacos"; C = "14B8A6"; D = "分别承担业务存储、缓存会话与服务治理。" },
        @{ X = 42;  Y = 316; T = "FastAPI + 机器学习"; C = "0284C7"; D = "承载寿命预测模型、模型热加载与异步任务处理。" },
        @{ X = 338; Y = 316; T = "Sa-Token"; C = "0F766E"; D = "实现统一登录态、权限校验与跨服务身份透传。" },
        @{ X = 634; Y = 316; T = "Spring AI + 工具调用"; C = "1D4ED8"; D = "结合本地数据工具实现解释型健康问答能力。" }
    )
    foreach ($t in $techCards) {
        Add-Card -Slide $slide -Left $t.X -Top $t.Y -Width 254 -Height 134 -Title $t.T -Text $t.D -AccentColor $t.C | Out-Null
    }
    Add-Footer -Slide $slide -PageNo 5

    # 6 章节页
    $slide = New-Slide -Presentation $presentation -Index 6 -BackgroundColor "081321"
    Add-DarkDecor -Slide $slide
    Add-Text -Slide $slide -Text "02" -Left 58 -Top 164 -Width 120 -Height 72 -FontSize 56 -FontColor "1E3A5F" -Bold | Out-Null
    Add-Text -Slide $slide -Text "系统结构与设计" -Left 58 -Top 230 -Width 280 -Height 32 -FontSize 28 -FontColor "F8FBFF" -Bold | Out-Null
    Add-Text -Slide $slide -Text "本章节仅展示结构设计与能力组织，不展示系统运行界面。" -Left 58 -Top 276 -Width 360 -Height 20 -FontSize 11 -FontColor "9DB0C7" | Out-Null
    Add-Footer -Slide $slide -PageNo 6 -Dark

    # 7 总体架构设计
    $slide = New-Slide -Presentation $presentation -Index 7 -BackgroundColor "F7FAFD"
    Add-LightDecor -Slide $slide
    Add-TitleBlock -Slide $slide -IndexText "03" -Title "系统总体架构设计" -Subtitle "应用层、网关层、业务层、基础层四层协同，形成清晰的职责边界"
    Add-RoundedRect -Slide $slide -Left 42 -Top 152 -Width 542 -Height 304 -FillColor "FFFFFF" -LineColor "DCE7F5" | Out-Null
    if (Test-Path $architecture) {
        $slide.Shapes.AddPicture($architecture, 0, -1, 56, 168, 514, 272) | Out-Null
    }
    Add-Card -Slide $slide -Left 618 -Top 152 -Width 300 -Height 72 -Title "前端与入口" -Text "前端应用通过网关统一访问后端服务，保证访问路径和鉴权逻辑一致。" -AccentColor "2563EB" | Out-Null
    Add-Card -Slide $slide -Left 618 -Top 240 -Width 300 -Height 72 -Title "服务分工" -Text "认证服务、数据服务、AI 服务、Python 预测服务分工明确，降低耦合。" -AccentColor "0EA5E9" | Out-Null
    Add-Card -Slide $slide -Left 618 -Top 328 -Width 300 -Height 72 -Title "基础设施" -Text "MySQL、Redis、Nacos、模型文件与大模型能力共同支撑平台运行。" -AccentColor "14B8A6" | Out-Null
    Add-Footer -Slide $slide -PageNo 7

    # 8 模块设计
    $slide = New-Slide -Presentation $presentation -Index 8 -BackgroundColor "F7FAFD"
    Add-LightDecor -Slide $slide
    Add-TitleBlock -Slide $slide -IndexText "04" -Title "核心模块与业务闭环设计" -Subtitle "参考答辩 PPT 的系统结构表达方式，重点展示模块而非界面"
    Add-RoundedRect -Slide $slide -Left 42 -Top 152 -Width 430 -Height 304 -FillColor "FFFFFF" -LineColor "DCE7F5" | Out-Null
    if (Test-Path $featureMap) {
        $slide.Shapes.AddPicture($featureMap, 0, -1, 58, 182, 398, 244) | Out-Null
    }
    Add-Card -Slide $slide -Left 506 -Top 152 -Width 186 -Height 136 -Title "普通用户侧" -Text "登录注册、个人健康数据、寿命预测、AI 助手、健康计划、国家寿命对比等功能形成个人健康管理闭环。" -AccentColor "2563EB" | Out-Null
    Add-Card -Slide $slide -Left 710 -Top 152 -Width 208 -Height 136 -Title "管理端" -Text "用户、角色、菜单、权限、问卷与操作日志等模块支撑平台治理与审计。" -AccentColor "0EA5E9" | Out-Null
    Add-Card -Slide $slide -Left 506 -Top 304 -Width 412 -Height 152 -Title "闭环逻辑" -Text "健康档案与体检数据作为输入，问卷和分层模型完成寿命预测，输出风险因素、健康建议与健康计划，再通过 AI 助手提供解释性问答，形成持续迭代的服务链路。" -AccentColor "14B8A6" | Out-Null
    Add-Footer -Slide $slide -PageNo 8

    # 9 数据可视化页
    $slide = New-Slide -Presentation $presentation -Index 9 -BackgroundColor "F7FAFD"
    Add-LightDecor -Slide $slide
    Add-TitleBlock -Slide $slide -IndexText "05" -Title "系统能力图谱" -Subtitle "本页为结构化可视化，不展示数据分析结果，只展示系统设计能力维度"
    Add-RoundedRect -Slide $slide -Left 52 -Top 164 -Width 260 -Height 260 -FillColor "FFFFFF" -LineColor "DCE7F5" | Out-Null
    Add-Circle -Slide $slide -Left 122 -Top 234 -Size 120 -FillColor "F7FAFD" -LineColor "D6EAFB" | Out-Null
    Add-Circle -Slide $slide -Left 148 -Top 260 -Size 68 -FillColor "E0F2FE" -LineColor "38BDF8" | Out-Null
    Add-Text -Slide $slide -Text "平台能力" -Left 138 -Top 280 -Width 88 -Height 20 -FontSize 14 -FontColor "0F172A" -Bold -Align 2 | Out-Null
    Add-Text -Slide $slide -Text "6 类服务协同" -Left 120 -Top 304 -Width 124 -Height 18 -FontSize 10 -FontColor "64748B" -Align 2 | Out-Null
    Add-Line -Slide $slide -X1 252 -Y1 270 -X2 294 -Y2 230 -Color "7DD3FC" -Weight 1.2 | Out-Null
    Add-Line -Slide $slide -X1 246 -Y1 332 -X2 294 -Y2 358 -Color "7DD3FC" -Weight 1.2 | Out-Null
    Add-Line -Slide $slide -X1 112 -Y1 230 -X2 78 -Y2 198 -Color "7DD3FC" -Weight 1.2 | Out-Null
    Add-Line -Slide $slide -X1 112 -Y1 360 -X2 74 -Y2 394 -Color "7DD3FC" -Weight 1.2 | Out-Null
    Add-Chip -Slide $slide -Text "3 类年龄段模型" -Left 282 -Top 214 -Width 118 -FillColor "E0F2FE" -TextColor "0369A1"
    Add-Chip -Slide $slide -Text "5 个健康维度" -Left 282 -Top 348 -Width 118 -FillColor "DCFCE7" -TextColor "15803D"
    Add-Chip -Slide $slide -Text "6 个治理模块" -Left 16 -Top 182 -Width 118 -FillColor "EDE9FE" -TextColor "7C3AED"
    Add-Chip -Slide $slide -Text "4 类安全机制" -Left 12 -Top 388 -Width 118 -FillColor "FEF3C7" -TextColor "B45309"
    Add-Card -Slide $slide -Left 364 -Top 164 -Width 258 -Height 120 -Title "能力维度 A" -Text "业务闭环：健康档案、体检报告、问卷预测、健康计划、AI 问答。" -AccentColor "2563EB" | Out-Null
    Add-Card -Slide $slide -Left 646 -Top 164 -Width 272 -Height 120 -Title "能力维度 B" -Text "工程支撑：网关鉴权、Redis 缓存、操作日志、微服务配置治理。" -AccentColor "0EA5E9" | Out-Null
    Add-Card -Slide $slide -Left 364 -Top 304 -Width 554 -Height 120 -Title "可视化表达" -Text "本项目具备图表展示、结构图展示、趋势展示与报告输出能力。答辩中本页用于概括系统能力，不替代实际运行演示，也不展示模型分析结果页。" -AccentColor "14B8A6" | Out-Null
    Add-Footer -Slide $slide -PageNo 9

    # 10 章节页
    $slide = New-Slide -Presentation $presentation -Index 10 -BackgroundColor "081321"
    Add-DarkDecor -Slide $slide
    Add-Text -Slide $slide -Text "03" -Left 58 -Top 164 -Width 120 -Height 72 -FontSize 56 -FontColor "1E3A5F" -Bold | Out-Null
    Add-Text -Slide $slide -Text "核心实现与项目过程" -Left 58 -Top 230 -Width 360 -Height 32 -FontSize 28 -FontColor "F8FBFF" -Bold | Out-Null
    Add-Text -Slide $slide -Text "重点讲清预测逻辑、数据治理与实施路径，不展示系统运行界面。" -Left 58 -Top 276 -Width 410 -Height 20 -FontSize 11 -FontColor "9DB0C7" | Out-Null
    Add-Footer -Slide $slide -PageNo 10 -Dark

    # 11 预测逻辑与闭环
    $slide = New-Slide -Presentation $presentation -Index 11 -BackgroundColor "F7FAFD"
    Add-LightDecor -Slide $slide
    Add-TitleBlock -Slide $slide -IndexText "06" -Title "预测逻辑与核心实现" -Subtitle "分年龄段建模 + 风险解释 + 健康计划生成，构成项目的技术核心"
    Add-Card -Slide $slide -Left 42 -Top 154 -Width 272 -Height 132 -Title "年龄分层策略" -Text "0-29、30-59、60+ 三个年龄段采用不同建模思路，提高输入特征与预测逻辑的针对性。" -AccentColor "2563EB" | Out-Null
    Add-Card -Slide $slide -Left 42 -Top 302 -Width 272 -Height 132 -Title "预测输出内容" -Text "系统输出预测寿命、置信度、健康评分、风险等级、风险因素和建议列表，强调可解释性与可执行性。" -AccentColor "0EA5E9" | Out-Null
    Add-RoundedRect -Slide $slide -Left 344 -Top 154 -Width 574 -Height 280 -FillColor "FFFFFF" -LineColor "DCE7F5" | Out-Null
    $steps = @(
        @{ X = 372; T = "健康数据输入" },
        @{ X = 500; T = "年龄分组问卷" },
        @{ X = 628; T = "预测模型推理" },
        @{ X = 756; T = "风险解释输出" }
    )
    foreach ($s in $steps) {
        Add-RoundedRect -Slide $slide -Left $s.X -Top 206 -Width 106 -Height 54 -FillColor "F7FAFD" -LineColor "DCE7F5" | Out-Null
        Add-Text -Slide $slide -Text $s.T -Left ($s.X + 8) -Top 223 -Width 90 -Height 20 -FontSize 11 -FontColor "0F172A" -Bold -Align 2 | Out-Null
    }
    Add-Line -Slide $slide -X1 478 -Y1 233 -X2 500 -Y2 233 -Color "38BDF8" -Weight 1.4 | Out-Null
    Add-Line -Slide $slide -X1 606 -Y1 233 -X2 628 -Y2 233 -Color "38BDF8" -Weight 1.4 | Out-Null
    Add-Line -Slide $slide -X1 734 -Y1 233 -X2 756 -Y2 233 -Color "38BDF8" -Weight 1.4 | Out-Null
    Add-RoundedRect -Slide $slide -Left 454 -Top 314 -Width 356 -Height 76 -FillColor "EEF6FF" -LineColor "D0E6FF" | Out-Null
    Add-Text -Slide $slide -Text "预测结果可直接转化为健康计划，并在 AI 助手中进行说明与追问，从而形成预测 -> 解释 -> 行动的闭环。" -Left 478 -Top 338 -Width 308 -Height 30 -FontSize 11 -FontColor "334155" -Align 2 | Out-Null
    Add-Footer -Slide $slide -PageNo 11

    # 12 数据库与安全治理
    $slide = New-Slide -Presentation $presentation -Index 12 -BackgroundColor "F7FAFD"
    Add-LightDecor -Slide $slide
    Add-TitleBlock -Slide $slide -IndexText "07" -Title "数据库设计与安全治理" -Subtitle "围绕实体建模与权限链路，保证系统的可维护性与安全性"
    Add-RoundedRect -Slide $slide -Left 438 -Top 154 -Width 480 -Height 280 -FillColor "FFFFFF" -LineColor "DCE7F5" | Out-Null
    if (Test-Path $erDiagram) {
        $slide.Shapes.AddPicture($erDiagram, 0, -1, 456, 178, 444, 232) | Out-Null
    }
    Add-Card -Slide $slide -Left 42 -Top 154 -Width 360 -Height 90 -Title "数据库主线" -Text "用户、角色、权限、菜单、健康数据、体检报告、问卷、预测记录、AI 会话等实体共同支撑完整业务。" -AccentColor "2563EB" | Out-Null
    Add-Card -Slide $slide -Left 42 -Top 260 -Width 360 -Height 90 -Title "权限治理" -Text "通过 Sa-Token 管理登录态，网关过滤器校验 Token，并将用户 ID、角色、权限透传到下游服务。" -AccentColor "0EA5E9" | Out-Null
    Add-Card -Slide $slide -Left 42 -Top 366 -Width 360 -Height 90 -Title "审计与缓存" -Text "Redis 提升权限与会话访问性能，操作日志记录关键行为，便于后续安全审计和问题追踪。" -AccentColor "14B8A6" | Out-Null
    Add-Footer -Slide $slide -PageNo 12

    # 13 时间轴页
    $slide = New-Slide -Presentation $presentation -Index 13 -BackgroundColor "F7FAFD"
    Add-LightDecor -Slide $slide
    Add-TitleBlock -Slide $slide -IndexText "08" -Title "项目实施时间轴" -Subtitle "用阶段推进方式说明项目从方案到成品的落地过程"
    Add-Line -Slide $slide -X1 80 -Y1 284 -X2 880 -Y2 284 -Color "C6D8EA" -Weight 2 | Out-Null
    $timeline = @(
        @{ X = 96;  T = "需求分析"; D = "梳理用户角色、功能边界与业务目标" },
        @{ X = 240; T = "技术选型"; D = "确定 Java 微服务 + Vue + Python 方案" },
        @{ X = 384; T = "数据建模"; D = "设计 ER、表结构与实体关系" },
        @{ X = 528; T = "核心实现"; D = "完成服务开发、接口联调与权限治理" },
        @{ X = 672; T = "预测能力"; D = "接入分层模型、问卷流程与 AI 解释" },
        @{ X = 816; T = "测试完善"; D = "完成功能验证、问题修复与答辩整理" }
    )
    foreach ($node in $timeline) {
        Add-Circle -Slide $slide -Left ($node.X - 10) -Top 274 -Size 20 -FillColor "38BDF8" -LineColor "38BDF8" | Out-Null
        Add-RoundedRect -Slide $slide -Left ($node.X - 54) -Top 188 -Width 108 -Height 64 -FillColor "FFFFFF" -LineColor "DCE7F5" | Out-Null
        Add-Text -Slide $slide -Text $node.T -Left ($node.X - 46) -Top 204 -Width 92 -Height 16 -FontSize 12 -FontColor "0F172A" -Bold -Align 2 | Out-Null
        Add-Text -Slide $slide -Text $node.D -Left ($node.X - 50) -Top 314 -Width 100 -Height 42 -FontSize 9 -FontColor "64748B" -Align 2 | Out-Null
        Add-Line -Slide $slide -X1 $node.X -Y1 252 -X2 $node.X -Y2 274 -Color "C6D8EA" -Weight 1.2 | Out-Null
        Add-Line -Slide $slide -X1 $node.X -Y1 294 -X2 $node.X -Y2 308 -Color "C6D8EA" -Weight 1.2 | Out-Null
    }
    Add-Footer -Slide $slide -PageNo 13

    # 14 总结页
    $slide = New-Slide -Presentation $presentation -Index 14 -BackgroundColor "F7FAFD"
    Add-LightDecor -Slide $slide
    Add-TitleBlock -Slide $slide -IndexText "09" -Title "总结与展望" -Subtitle "概括项目成果，不展开系统演示与模型分析页"
    Add-Card -Slide $slide -Left 42 -Top 160 -Width 276 -Height 138 -Title "项目成果" -Text "完成了基于 Java 微服务、Vue 前端与 Python 预测服务的寿命预测平台，实现多模块协同与完整业务闭环。" -AccentColor "2563EB" | Out-Null
    Add-Card -Slide $slide -Left 342 -Top 160 -Width 276 -Height 138 -Title "工程价值" -Text "项目不仅关注模型推理，还兼顾权限治理、日志审计、服务治理和后续扩展能力，具备良好的工程完整性。" -AccentColor "0EA5E9" | Out-Null
    Add-Card -Slide $slide -Left 642 -Top 160 -Width 276 -Height 138 -Title "应用前景" -Text "可作为健康管理、科研分析和风险评估场景的技术雏形，并为后续引入更多真实数据提供基础。" -AccentColor "14B8A6" | Out-Null
    Add-RoundedRect -Slide $slide -Left 42 -Top 330 -Width 876 -Height 120 -FillColor "FFFFFF" -LineColor "DCE7F5" | Out-Null
    Add-Text -Slide $slide -Text "后续优化方向" -Left 62 -Top 348 -Width 140 -Height 18 -FontSize 16 -FontColor "0F172A" -Bold | Out-Null
    Add-Text -Slide $slide -Text "1. 持续扩大真实样本与长期跟踪数据，提高模型稳健性。`n2. 引入更强的模型解释机制，提升预测透明度与可信度。`n3. 继续完善健康干预策略和知识库内容，增强 AI 助手的专业支撑能力。" -Left 62 -Top 380 -Width 824 -Height 48 -FontSize 11 -FontColor "475569" | Out-Null
    Add-Footer -Slide $slide -PageNo 14

    # 15 结束页
    $slide = New-Slide -Presentation $presentation -Index 15 -BackgroundColor "081321"
    Add-DarkDecor -Slide $slide
    Add-Text -Slide $slide -Text "答辩结束" -Left 58 -Top 180 -Width 220 -Height 40 -FontSize 34 -FontColor "F8FBFF" -Bold | Out-Null
    Add-Text -Slide $slide -Text "感谢各位老师批评指正" -Left 58 -Top 232 -Width 320 -Height 26 -FontSize 20 -FontColor "8DD7FF" -Bold | Out-Null
    Add-Line -Slide $slide -X1 58 -Y1 278 -X2 366 -Y2 278 -Color "24446B" -Weight 1 -Transparency 0.1 | Out-Null
    Add-Text -Slide $slide -Text "基于 Java 的寿命预测系统设计与实现`n郑海波  |  2022级数据科学与大数据技术07班" -Left 58 -Top 304 -Width 360 -Height 42 -FontSize 12 -FontColor "D8E3EF" | Out-Null
    Add-RoundedRect -Slide $slide -Left 570 -Top 176 -Width 288 -Height 162 -FillColor "0D1E32" -LineColor "1F3856" | Out-Null
    Add-Text -Slide $slide -Text "答辩说明" -Left 594 -Top 198 -Width 100 -Height 18 -FontSize 15 -FontColor "8DD7FF" -Bold | Out-Null
    Add-Text -Slide $slide -Text "本 PPT 重点展示技术路线、系统结构、核心设计和项目过程。系统运行演示将在答辩现场单独进行。" -Left 594 -Top 232 -Width 238 -Height 56 -FontSize 11 -FontColor "D8E3EF" | Out-Null

    $presentation.SaveAs($outputPath, 24)
    Write-Output $outputPath
}
finally {
    if ($presentation -ne $null) {
        $presentation.Close()
        [void][System.Runtime.InteropServices.Marshal]::ReleaseComObject($presentation)
    }
    if ($ppt -ne $null) {
        $ppt.Quit()
        [void][System.Runtime.InteropServices.Marshal]::ReleaseComObject($ppt)
    }
    [GC]::Collect()
    [GC]::WaitForPendingFinalizers()
}


