param(
    [string]$RepoRoot = "E:\desktop\life-prediction-mics"
)

$ErrorActionPreference = "Stop"

# 基于项目现有文档、论文插图与系统截图生成最终答辩 PPT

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
        [single]$Weight = 1.0
    )
    if ([string]::IsNullOrWhiteSpace($LineColor)) {
        $Shape.Line.Visible = 0
        return
    }
    $Shape.Line.Visible = -1
    $Shape.Line.ForeColor.RGB = Get-RgbValue $LineColor
    $Shape.Line.Weight = $Weight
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
        [double]$Transparency = 0
    )
    $shape = $Slide.Shapes.AddShape(5, $Left, $Top, $Width, $Height)
    $shape.Adjustments.Item(1) = 0.18
    Set-ShapeFill -Shape $shape -FillColor $FillColor -Transparency $Transparency
    Set-ShapeLine -Shape $shape -LineColor $LineColor
    return $shape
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
        [double]$Transparency = 0
    )
    $shape = $Slide.Shapes.AddShape(1, $Left, $Top, $Width, $Height)
    Set-ShapeFill -Shape $shape -FillColor $FillColor -Transparency $Transparency
    Set-ShapeLine -Shape $shape -LineColor $LineColor
    return $shape
}

function Add-Oval {
    param(
        $Slide,
        [double]$Left,
        [double]$Top,
        [double]$Width,
        [double]$Height,
        [string]$FillColor,
        [double]$Transparency = 0.2
    )
    $shape = $Slide.Shapes.AddShape(9, $Left, $Top, $Width, $Height)
    Set-ShapeFill -Shape $shape -FillColor $FillColor -Transparency $Transparency
    $shape.Line.Visible = 0
    return $shape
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
        [string]$FontColor = "1E293B",
        [string]$FontName = "Microsoft YaHei",
        [switch]$Bold,
        [switch]$Italic,
        [int]$Align = 1,
        [double]$MarginLeft = 4,
        [double]$MarginRight = 4,
        [double]$MarginTop = 2,
        [double]$MarginBottom = 2
    )
    $box = $Slide.Shapes.AddTextbox(1, $Left, $Top, $Width, $Height)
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

function Add-PictureCard {
    param(
        $Slide,
        [string]$Path,
        [double]$Left,
        [double]$Top,
        [double]$Width,
        [double]$Height,
        [string]$CardColor = "FFFFFF",
        [string]$BorderColor = "E2E8F0",
        [double]$Rotation = 0
    )
    if (-not (Test-Path $Path)) {
        return $null
    }
    $card = Add-RoundedRect -Slide $Slide -Left ($Left - 6) -Top ($Top - 6) -Width ($Width + 12) -Height ($Height + 12) -FillColor $CardColor -LineColor $BorderColor
    $card.Rotation = $Rotation
    $card.Shadow.Visible = -1
    $card.Shadow.ForeColor.RGB = Get-RgbValue "0F172A"
    $card.Shadow.Transparency = 0.72
    $card.Shadow.Blur = 8
    $card.Shadow.OffsetX = 2
    $card.Shadow.OffsetY = 3
    $picture = $Slide.Shapes.AddPicture($Path, 0, -1, $Left, $Top, $Width, $Height)
    $picture.Rotation = $Rotation
    return @($card, $picture)
}

function Add-TitleBlock {
    param(
        $Slide,
        [string]$IndexText,
        [string]$Title,
        [string]$Subtitle = "",
        [switch]$Dark
    )
    $accent = if ($Dark) { "5EEAD4" } else { "0F766E" }
    $titleColor = if ($Dark) { "F8FAFC" } else { "0F172A" }
    $subColor = if ($Dark) { "CBD5E1" } else { "475569" }
    Add-RoundedRect -Slide $Slide -Left 36 -Top 28 -Width 72 -Height 24 -FillColor $accent | Out-Null
    Add-Text -Slide $Slide -Text $IndexText -Left 44 -Top 30 -Width 56 -Height 20 -FontSize 12 -FontColor $(if ($Dark) { "082F49" } else { "FFFFFF" }) -Bold -Align 2 | Out-Null
    Add-Text -Slide $Slide -Text $Title -Left 36 -Top 62 -Width 620 -Height 34 -FontSize 26 -FontColor $titleColor -Bold | Out-Null
    if ($Subtitle) {
        Add-Text -Slide $Slide -Text $Subtitle -Left 36 -Top 96 -Width 700 -Height 28 -FontSize 11 -FontColor $subColor | Out-Null
    }
}

function Add-Footer {
    param(
        $Slide,
        [int]$PageNo,
        [switch]$Dark
    )
    Add-Rect -Slide $Slide -Left 36 -Top 516 -Width 888 -Height 1.2 -FillColor $(if ($Dark) { "334155" } else { "CBD5E1" }) | Out-Null
    Add-Text -Slide $Slide -Text "基于 Java 的寿命预测系统设计与实现" -Left 36 -Top 520 -Width 300 -Height 14 -FontSize 8 -FontColor $(if ($Dark) { "94A3B8" } else { "64748B" }) | Out-Null
    Add-Text -Slide $Slide -Text ("{0:d2}" -f $PageNo) -Left 878 -Top 517 -Width 44 -Height 16 -FontSize 10 -FontColor $(if ($Dark) { "94A3B8" } else { "64748B" }) -Bold -Align 3 | Out-Null
}

function Add-LightDecor {
    param($Slide)
    Add-Oval -Slide $Slide -Left 760 -Top -80 -Width 220 -Height 220 -FillColor "CCFBF1" -Transparency 0.08 | Out-Null
    Add-Oval -Slide $Slide -Left -60 -Top 420 -Width 180 -Height 180 -FillColor "DBEAFE" -Transparency 0.12 | Out-Null
    Add-Oval -Slide $Slide -Left 812 -Top 420 -Width 220 -Height 220 -FillColor "FFEDD5" -Transparency 0.18 | Out-Null
}

function Add-DarkDecor {
    param($Slide)
    Add-Oval -Slide $Slide -Left 700 -Top -60 -Width 260 -Height 260 -FillColor "0EA5A4" -Transparency 0.82 | Out-Null
    Add-Oval -Slide $Slide -Left -90 -Top 350 -Width 260 -Height 260 -FillColor "1D4ED8" -Transparency 0.88 | Out-Null
    Add-Oval -Slide $Slide -Left 760 -Top 340 -Width 220 -Height 220 -FillColor "FB923C" -Transparency 0.9 | Out-Null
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
$outputPath = Join-Path $RepoRoot "docs\答辩PPT素材\基于Java的寿命预测系统-答辩最终版.pptx"
$chartPath = Join-Path $RepoRoot "life-prediction-pre-py\notebooks\output\4_3_data_analysis\overview.png"

$assets = @{
    Logo             = Join-Path $assetDir "image1.jpeg"
    FeatureMap       = Join-Path $assetDir "image5.png"
    Architecture     = Join-Path $assetDir "image6.png"
    ErDiagram        = Join-Path $assetDir "image16.png"
    Home             = Join-Path $assetDir "image30.png"
    Register         = Join-Path $assetDir "image31.png"
    Login            = Join-Path $assetDir "image32.png"
    Dashboard        = Join-Path $assetDir "image33.png"
    Questionnaire    = Join-Path $assetDir "image34.png"
    PersonalHealth   = Join-Path $assetDir "image35.png"
    PredictionForm   = Join-Path $assetDir "image36.png"
    PredictionResult = Join-Path $assetDir "image37.png"
    Report           = Join-Path $assetDir "image38.png"
    Plan             = Join-Path $assetDir "image39.png"
    AiChat           = Join-Path $assetDir "image40.png"
    Checkup          = Join-Path $assetDir "image41.png"
    Menu             = Join-Path $assetDir "image42.png"
    WorldData        = Join-Path $assetDir "image43.png"
    UserManage       = Join-Path $assetDir "image44.png"
    RoleManage       = Join-Path $assetDir "image45.png"
    OperationLog     = Join-Path $assetDir "image46.png"
}

if (Test-Path $outputPath) {
    Remove-Item -Force $outputPath
}

$powerPoint = $null
$presentation = $null

try {
    $powerPoint = New-Object -ComObject PowerPoint.Application
    $powerPoint.Visible = -1
    $presentation = $powerPoint.Presentations.Add()
    $presentation.PageSetup.SlideWidth = 960
    $presentation.PageSetup.SlideHeight = 540

    # 封面页
    $slide = New-Slide -Presentation $presentation -Index 1 -BackgroundColor "0B1324"
    Add-DarkDecor -Slide $slide
    Add-RoundedRect -Slide $slide -Left 42 -Top 42 -Width 114 -Height 36 -FillColor "F8FAFC" | Out-Null
    if (Test-Path $assets.Logo) {
        $slide.Shapes.AddPicture($assets.Logo, 0, -1, 48, 48, 102, 24) | Out-Null
    }
    Add-Text -Slide $slide -Text "毕业设计答辩" -Left 42 -Top 104 -Width 180 -Height 20 -FontSize 14 -FontColor "5EEAD4" -Bold | Out-Null
    Add-Text -Slide $slide -Text "基于 Java 的寿命预测系统`n设计与实现" -Left 42 -Top 130 -Width 420 -Height 120 -FontSize 28 -FontColor "F8FAFC" -Bold | Out-Null
    Add-Text -Slide $slide -Text "面向健康数据分析、寿命预测、AI 健康问答与后台治理的一体化微服务系统" -Left 42 -Top 246 -Width 420 -Height 38 -FontSize 13 -FontColor "CBD5E1" | Out-Null
    Add-RoundedRect -Slide $slide -Left 42 -Top 304 -Width 382 -Height 108 -FillColor "12213B" -LineColor "1E3A5F" | Out-Null
    Add-Text -Slide $slide -Text "学院：人工智能与大数据学院`n专业班级：2022级数据科学与大数据技术07班`n学生姓名：郑海波`n学号：2211200528`n指导教师：张强 副教授`n答辩时间：2026年5月" -Left 54 -Top 316 -Width 352 -Height 92 -FontSize 11 -FontColor "E2E8F0" | Out-Null
    Add-RoundedRect -Slide $slide -Left 42 -Top 430 -Width 330 -Height 28 -FillColor "0F766E" | Out-Null
    Add-Text -Slide $slide -Text "关键词：微服务 / 机器学习 / 健康管理 / AI 助手 / 数据可视化" -Left 54 -Top 435 -Width 312 -Height 18 -FontSize 10 -FontColor "ECFEFF" -Bold | Out-Null
    Add-PictureCard -Slide $slide -Path $assets.Home -Left 520 -Top 78 -Width 356 -Height 168 -Rotation -4 | Out-Null
    Add-PictureCard -Slide $slide -Path $assets.Dashboard -Left 560 -Top 214 -Width 318 -Height 178 -Rotation 3 | Out-Null
    Add-PictureCard -Slide $slide -Path $assets.PredictionResult -Left 474 -Top 314 -Width 252 -Height 152 -Rotation -6 | Out-Null

    # 背景与意义
    $slide = New-Slide -Presentation $presentation -Index 2 -BackgroundColor "F6FBFF"
    Add-LightDecor -Slide $slide
    Add-TitleBlock -Slide $slide -IndexText "01" -Title "研究背景与课题意义" -Subtitle "立足于老龄化趋势与精准健康管理需求，构建一套兼顾预测、分析、问答与管理的完整系统"
    $cards = @(
        @{ Left = 36;  Top = 150; W = 260; H = 112; Title = "现实驱动"; Color = "DBEAFE"; Accent = "2563EB"; Text = "全球老龄化加剧，健康中国2030推动个性化、前置化健康管理成为现实需求。" },
        @{ Left = 314; Top = 150; W = 260; H = 112; Title = "技术驱动"; Color = "CCFBF1"; Accent = "0F766E"; Text = "大数据、机器学习、Spring Cloud 与 Python AI 生态已经具备工程落地条件。" },
        @{ Left = 592; Top = 150; W = 332; H = 112; Title = "应用驱动"; Color = "FFEDD5"; Accent = "C2410C"; Text = "可服务于科研机构、保险精算与健康管理机构，具备研究价值与业务转化空间。" }
    )
    foreach ($item in $cards) {
        Add-RoundedRect -Slide $slide -Left $item.Left -Top $item.Top -Width $item.W -Height $item.H -FillColor $item.Color | Out-Null
        Add-Text -Slide $slide -Text $item.Title -Left ($item.Left + 18) -Top ($item.Top + 16) -Width 90 -Height 18 -FontSize 15 -FontColor $item.Accent -Bold | Out-Null
        Add-Text -Slide $slide -Text $item.Text -Left ($item.Left + 18) -Top ($item.Top + 42) -Width ($item.W - 36) -Height 52 -FontSize 11 -FontColor "334155" | Out-Null
    }
    Add-RoundedRect -Slide $slide -Left 36 -Top 290 -Width 888 -Height 170 -FillColor "FFFFFF" -LineColor "E2E8F0" | Out-Null
    Add-Text -Slide $slide -Text "论文摘要关键信息" -Left 56 -Top 310 -Width 180 -Height 20 -FontSize 16 -FontColor "0F172A" -Bold | Out-Null
    Add-Text -Slide $slide -Text "本课题以 Java 微服务为后端底座，融合 Vue 3 前端、Python 预测服务与 AI 健康助手，围绕健康数据采集 -> 寿命预测 -> 分析报告 -> 健康计划 -> 智能问答形成业务闭环。论文结论指出，系统运行稳定，预测模型准确率良好，响应时间能够满足高并发场景下的使用要求。" -Left 56 -Top 342 -Width 552 -Height 86 -FontSize 12 -FontColor "334155" | Out-Null
    Add-RoundedRect -Slide $slide -Left 644 -Top 312 -Width 246 -Height 118 -FillColor "0F172A" | Out-Null
    Add-Text -Slide $slide -Text "课题定位" -Left 664 -Top 328 -Width 100 -Height 18 -FontSize 16 -FontColor "5EEAD4" -Bold | Out-Null
    Add-Text -Slide $slide -Text "精准健康预测平台`n多源数据驱动`n微服务高可用架构`n兼顾个人用户与管理端" -Left 664 -Top 360 -Width 200 -Height 60 -FontSize 12 -FontColor "E2E8F0" | Out-Null
    Add-Footer -Slide $slide -PageNo 2

    # 目标与创新
    $slide = New-Slide -Presentation $presentation -Index 3 -BackgroundColor "F8FAFC"
    Add-LightDecor -Slide $slide
    Add-TitleBlock -Slide $slide -IndexText "02" -Title "系统目标、应用场景与创新点" -Subtitle "将传统静态寿命统计升级为个体化、动态化、可交互的健康决策支持平台"
    Add-RoundedRect -Slide $slide -Left 36 -Top 144 -Width 430 -Height 312 -FillColor "FFFFFF" -LineColor "E2E8F0" | Out-Null
    Add-Text -Slide $slide -Text "三类应用场景" -Left 56 -Top 164 -Width 140 -Height 20 -FontSize 16 -FontColor "0F172A" -Bold | Out-Null
    Add-Text -Slide $slide -Text "1. 普通用户：录入健康档案、查看寿命预测、生成健康计划、使用 AI 助手。`n2. 管理人员：管理用户、角色、权限、菜单、问卷与操作日志。`n3. 科研与行业：分析国家寿命数据、对比区域趋势，为精算与健康研究提供参考。" -Left 56 -Top 196 -Width 386 -Height 96 -FontSize 12 -FontColor "334155" | Out-Null
    Add-Text -Slide $slide -Text "四个项目亮点" -Left 56 -Top 314 -Width 140 -Height 20 -FontSize 16 -FontColor "0F172A" -Bold | Out-Null
    $highlights = @(
        "分年龄段建模：0-29 / 30-59 / 60+ 使用不同策略",
        "多语言协同：Java 负责微服务，Python 负责模型推理",
        "智能闭环：预测结果可直达健康计划与 AI 咨询",
        "管理治理完整：RBAC、动态菜单、日志审计一体化"
    )
    for ($i = 0; $i -lt $highlights.Count; $i++) {
        Add-RoundedRect -Slide $slide -Left 56 -Top (348 + 26 * $i) -Width 388 -Height 20 -FillColor $(if ($i % 2 -eq 0) { "EFF6FF" } else { "ECFDF5" }) | Out-Null
        Add-Text -Slide $slide -Text ("0{0}  {1}" -f ($i + 1), $highlights[$i]) -Left 66 -Top (351 + 26 * $i) -Width 360 -Height 14 -FontSize 10 -FontColor "1E293B" | Out-Null
    }
    Add-PictureCard -Slide $slide -Path $assets.FeatureMap -Left 512 -Top 160 -Width 398 -Height 266 | Out-Null
    Add-RoundedRect -Slide $slide -Left 512 -Top 440 -Width 398 -Height 34 -FillColor "0F172A" | Out-Null
    Add-Text -Slide $slide -Text "项目功能已覆盖用户端、后台管理端与宏观数据分析端，具备完整答辩展示链路。" -Left 530 -Top 448 -Width 360 -Height 18 -FontSize 10 -FontColor "E2E8F0" | Out-Null
    Add-Footer -Slide $slide -PageNo 3

    # 总体架构
    $slide = New-Slide -Presentation $presentation -Index 4 -BackgroundColor "F8FAFC"
    Add-LightDecor -Slide $slide
    Add-TitleBlock -Slide $slide -IndexText "03" -Title "系统总体架构设计" -Subtitle "采用前后端分离 + Spring Cloud Alibaba 微服务 + Python 预测服务的异构协同方案"
    Add-PictureCard -Slide $slide -Path $assets.Architecture -Left 36 -Top 142 -Width 574 -Height 330 | Out-Null
    Add-RoundedRect -Slide $slide -Left 640 -Top 144 -Width 284 -Height 328 -FillColor "0F172A" | Out-Null
    Add-Text -Slide $slide -Text "服务组成" -Left 662 -Top 162 -Width 120 -Height 18 -FontSize 16 -FontColor "5EEAD4" -Bold | Out-Null
    Add-Text -Slide $slide -Text "前端：Vue 3 + TypeScript`n网关：Gateway 统一入口、鉴权与路由`n认证服务：用户、角色、权限、菜单、日志`n数据服务：健康档案、体检报告、问卷、统计分析`nAI 服务：Spring AI + 工具调用 + 会话管理`n预测服务：FastAPI + XGBoost / PyTorch + 增量训练" -Left 662 -Top 194 -Width 232 -Height 148 -FontSize 11 -FontColor "E2E8F0" | Out-Null
    Add-Text -Slide $slide -Text "基础设施" -Left 662 -Top 352 -Width 120 -Height 18 -FontSize 16 -FontColor "FDE68A" -Bold | Out-Null
    Add-Text -Slide $slide -Text "MySQL：业务数据持久化`nRedis：会话、缓存与异步任务`nNacos：服务注册与配置中心`n智谱模型：健康问答与报告解析`n模型文件：三类年龄段寿命预测模型" -Left 662 -Top 384 -Width 232 -Height 84 -FontSize 11 -FontColor "CBD5E1" | Out-Null
    Add-Footer -Slide $slide -PageNo 4

    # 核心功能
    $slide = New-Slide -Presentation $presentation -Index 5 -BackgroundColor "F6FBFF"
    Add-LightDecor -Slide $slide
    Add-TitleBlock -Slide $slide -IndexText "04" -Title "核心业务功能全景" -Subtitle "覆盖用户侧健康管理、预测分析、AI 咨询与后台治理"
    $featureCards = @(
        @{ X = 36;  Y = 152; Title = "用户与权限"; Text = "注册登录、Sa-Token 认证、角色/权限/菜单一体化" ; Fill = "DBEAFE"; Accent = "1D4ED8" },
        @{ X = 252; Y = 152; Title = "健康档案"; Text = "录入身高体重、血压血糖、睡眠、运动等健康指标" ; Fill = "CCFBF1"; Accent = "0F766E" },
        @{ X = 468; Y = 152; Title = "体检报告"; Text = "支持体检指标管理，并基于模型进行智能解析与回填" ; Fill = "EDE9FE"; Accent = "7C3AED" },
        @{ X = 684; Y = 152; Title = "寿命预测"; Text = "按年龄分层问卷与模型策略，返回寿命、评分、风险因子" ; Fill = "FFEDD5"; Accent = "C2410C" },
        @{ X = 36;  Y = 290; Title = "健康计划"; Text = "将预测建议转化为待执行计划，形成长期干预闭环" ; Fill = "FEF3C7"; Accent = "B45309" },
        @{ X = 252; Y = 290; Title = "AI 健康助手"; Text = "调用本地数据库工具，结合真实个人数据进行问答" ; Fill = "DCFCE7"; Accent = "15803D" },
        @{ X = 468; Y = 290; Title = "国家寿命数据"; Text = "3D 地球、区域对比、趋势分析与明细查询" ; Fill = "E0F2FE"; Accent = "0369A1" },
        @{ X = 684; Y = 290; Title = "系统管理"; Text = "用户、角色、权限、菜单、问卷、日志等后台能力" ; Fill = "FCE7F3"; Accent = "BE185D" }
    )
    foreach ($card in $featureCards) {
        Add-RoundedRect -Slide $slide -Left $card.X -Top $card.Y -Width 192 -Height 108 -FillColor $card.Fill | Out-Null
        Add-Text -Slide $slide -Text $card.Title -Left ($card.X + 14) -Top ($card.Y + 14) -Width 120 -Height 18 -FontSize 15 -FontColor $card.Accent -Bold | Out-Null
        Add-Text -Slide $slide -Text $card.Text -Left ($card.X + 14) -Top ($card.Y + 42) -Width 162 -Height 48 -FontSize 10 -FontColor "334155" | Out-Null
    }
    Add-Footer -Slide $slide -PageNo 5

    # 数据链路与业务闭环
    $slide = New-Slide -Presentation $presentation -Index 6 -BackgroundColor "FFFFFF"
    Add-LightDecor -Slide $slide
    Add-TitleBlock -Slide $slide -IndexText "05" -Title "数据来源与业务闭环" -Subtitle "从数据采集、问卷预测到报告生成、计划执行与 AI 解释形成完整链路"
    $workflow = @(
        @{ X = 54;  Title = "健康档案"; Fill = "DBEAFE" },
        @{ X = 214; Title = "分层问卷"; Fill = "CCFBF1" },
        @{ X = 374; Title = "预测模型"; Fill = "FEF3C7" },
        @{ X = 534; Title = "分析报告"; Fill = "F3E8FF" },
        @{ X = 694; Title = "健康计划"; Fill = "DCFCE7" },
        @{ X = 854; Title = "AI 解释"; Fill = "FFEDD5" }
    )
    foreach ($node in $workflow) {
        Add-RoundedRect -Slide $slide -Left ($node.X - 42) -Top 156 -Width 96 -Height 48 -FillColor $node.Fill | Out-Null
        Add-Text -Slide $slide -Text $node.Title -Left ($node.X - 34) -Top 171 -Width 80 -Height 18 -FontSize 12 -FontColor "0F172A" -Bold -Align 2 | Out-Null
    }
    for ($i = 0; $i -lt 5; $i++) {
        Add-Rect -Slide $slide -Left (110 + 160 * $i) -Top 179 -Width 62 -Height 2 -FillColor "94A3B8" | Out-Null
        Add-Text -Slide $slide -Text "→" -Left (136 + 160 * $i) -Top 164 -Width 10 -Height 18 -FontSize 16 -FontColor "64748B" -Bold | Out-Null
    }
    Add-RoundedRect -Slide $slide -Left 36 -Top 238 -Width 412 -Height 226 -FillColor "0F172A" | Out-Null
    Add-Text -Slide $slide -Text "系统输入数据来源" -Left 56 -Top 256 -Width 180 -Height 20 -FontSize 16 -FontColor "5EEAD4" -Bold | Out-Null
    Add-Text -Slide $slide -Text "1. 全球公开数据：Kaggle / WHO Life Expectancy Prediction 数据集。`n2. 用户个人数据：身高、体重、BMI、血压、血糖、睡眠、运动、家族史等。`n3. 体检报告数据：血脂、血糖、肝肾功能等指标。`n4. 问卷作答数据：年龄分组问卷题目与答案。`n5. 系统交互数据：预测历史、AI 会话、健康计划与操作日志。" -Left 56 -Top 290 -Width 356 -Height 132 -FontSize 11 -FontColor "E2E8F0" | Out-Null
    Add-PictureCard -Slide $slide -Path $assets.PersonalHealth -Left 492 -Top 244 -Width 188 -Height 118 | Out-Null
    Add-PictureCard -Slide $slide -Path $assets.PredictionForm -Left 706 -Top 244 -Width 188 -Height 118 | Out-Null
    Add-PictureCard -Slide $slide -Path $assets.PredictionResult -Left 492 -Top 378 -Width 188 -Height 118 | Out-Null
    Add-PictureCard -Slide $slide -Path $assets.Report -Left 706 -Top 378 -Width 188 -Height 118 | Out-Null
    Add-Footer -Slide $slide -PageNo 6

    # 模型设计
    $slide = New-Slide -Presentation $presentation -Index 7 -BackgroundColor "0B1324"
    Add-DarkDecor -Slide $slide
    Add-TitleBlock -Slide $slide -IndexText "06" -Title "预测模型设计与工程化方案" -Subtitle "围绕分年龄段建模、健康评分、模型持久化与增量训练构建完整预测引擎" -Dark
    $modelCards = @(
        @{ X = 36;  Fill = "11253E"; Accent = "60A5FA"; Title = "0-29 岁"; Algo = "XGBoost 回归"; Detail = "关注遗传背景、成长环境、行为风险与心理稳定性。" },
        @{ X = 264; Fill = "102B2A"; Accent = "34D399"; Title = "30-59 岁"; Algo = "深度学习 + Cox 风险思路"; Detail = "关注 BMI、血压、吸烟、活动水平、压力与家族史。" },
        @{ X = 492; Fill = "332014"; Accent = "FBBF24"; Title = "60+ 岁"; Algo = "XGBoost 生存风险思路"; Detail = "关注 ADL、认知能力、慢病数量与老年健康风险。" }
    )
    foreach ($card in $modelCards) {
        Add-RoundedRect -Slide $slide -Left $card.X -Top 152 -Width 200 -Height 180 -FillColor $card.Fill -LineColor "1E293B" | Out-Null
        Add-Text -Slide $slide -Text $card.Title -Left ($card.X + 18) -Top 170 -Width 120 -Height 20 -FontSize 18 -FontColor $card.Accent -Bold | Out-Null
        Add-Text -Slide $slide -Text $card.Algo -Left ($card.X + 18) -Top 204 -Width 164 -Height 22 -FontSize 12 -FontColor "F8FAFC" -Bold | Out-Null
        Add-Text -Slide $slide -Text $card.Detail -Left ($card.X + 18) -Top 238 -Width 164 -Height 54 -FontSize 10 -FontColor "CBD5E1" | Out-Null
    }
    Add-RoundedRect -Slide $slide -Left 720 -Top 152 -Width 204 -Height 180 -FillColor "101A2D" -LineColor "1E293B" | Out-Null
    Add-Text -Slide $slide -Text "工程特性" -Left 738 -Top 170 -Width 120 -Height 20 -FontSize 18 -FontColor "5EEAD4" -Bold | Out-Null
    Add-Text -Slide $slide -Text "模型版本：2.0.0`n训练样本：每年龄段 10000`n模型持久化：pkl / pth / scaler`n自动收集预测样本并落盘`n每日凌晨 2 点执行增量训练`n支持手动触发训练与模型重载" -Left 738 -Top 204 -Width 156 -Height 96 -FontSize 10 -FontColor "CBD5E1" | Out-Null
    Add-RoundedRect -Slide $slide -Left 36 -Top 364 -Width 888 -Height 112 -FillColor "0F1F38" -LineColor "1E293B" | Out-Null
    Add-Text -Slide $slide -Text "项目中融合了生活方式、生理指标、遗传与家族史、环境暴露、医疗干预五个健康维度评分。模型输出不仅包含预测寿命，还包括置信度、健康评分、风险等级、风险因素与个性化建议，便于后续生成可执行的健康计划。" -Left 56 -Top 392 -Width 844 -Height 52 -FontSize 12 -FontColor "E2E8F0" | Out-Null
    Add-Footer -Slide $slide -PageNo 7 -Dark

    # 数据分析与优化
    $slide = New-Slide -Presentation $presentation -Index 8 -BackgroundColor "F8FAFC"
    Add-LightDecor -Slide $slide
    Add-TitleBlock -Slide $slide -IndexText "07" -Title "数据分析结果与模型优化" -Subtitle "结合 notebooks 输出图表、模型优化报告与采集样本分析结果进行展示"
    Add-PictureCard -Slide $slide -Path $chartPath -Left 36 -Top 148 -Width 540 -Height 284 | Out-Null
    Add-RoundedRect -Slide $slide -Left 606 -Top 148 -Width 318 -Height 284 -FillColor "FFFFFF" -LineColor "E2E8F0" | Out-Null
    Add-Text -Slide $slide -Text "阶段性数据结论" -Left 626 -Top 168 -Width 150 -Height 20 -FontSize 16 -FontColor "0F172A" -Bold | Out-Null
    Add-Text -Slide $slide -Text "累计样本：40 条，10 个 JSON 文件`n年龄分布：0-29 组 14 条，30-59 组 24 条，60+ 组 2 条`n平均预测寿命：83.45 / 93.48 / 77.05 岁`n发现问题：19 条重复记录，字段口径仍在迭代`n结论：当前更适合作为阶段性工程验证与模型优化依据" -Left 626 -Top 202 -Width 264 -Height 112 -FontSize 11 -FontColor "334155" | Out-Null
    Add-Text -Slide $slide -Text "模型优化动作" -Left 626 -Top 326 -Width 150 -Height 18 -FontSize 16 -FontColor "0F172A" -Bold | Out-Null
    Add-Text -Slide $slide -Text "• 模型持久化到 model_files`n• 自动收集预测请求作为再训练样本`n• 支持每日凌晨 2 点增量训练`n• 60+ 模型补齐预测寿命输出`n• 支持元数据查询、模型热重载" -Left 626 -Top 354 -Width 264 -Height 82 -FontSize 11 -FontColor "334155" | Out-Null
    Add-Footer -Slide $slide -PageNo 8

    # 数据库与安全
    $slide = New-Slide -Presentation $presentation -Index 9 -BackgroundColor "FFFFFF"
    Add-LightDecor -Slide $slide
    Add-TitleBlock -Slide $slide -IndexText "08" -Title "数据库设计与安全治理" -Subtitle "围绕 RBAC、健康数据、问卷预测与 AI 会话建立实体关系，并在网关层完成鉴权传递"
    Add-PictureCard -Slide $slide -Path $assets.ErDiagram -Left 416 -Top 146 -Width 508 -Height 320 | Out-Null
    Add-RoundedRect -Slide $slide -Left 36 -Top 146 -Width 344 -Height 320 -FillColor "0F172A" | Out-Null
    Add-Text -Slide $slide -Text "核心实体主线" -Left 56 -Top 164 -Width 140 -Height 20 -FontSize 16 -FontColor "5EEAD4" -Bold | Out-Null
    Add-Text -Slide $slide -Text "1. 认证治理：用户、角色、权限、菜单、用户角色、角色权限、角色菜单、操作日志。`n2. 健康业务：个人健康数据、体检报告、健康计划、问卷、题目、答案、预测记录、国家寿命数据。`n3. AI 交互：会话实体 + 消息实体，维护上下文与历史问答。`n4. 审计追踪：日志、TraceId、用户标识与权限头部贯穿网关到下游服务。" -Left 56 -Top 196 -Width 292 -Height 134 -FontSize 11 -FontColor "E2E8F0" | Out-Null
    Add-Text -Slide $slide -Text "安全机制" -Left 56 -Top 344 -Width 120 -Height 18 -FontSize 16 -FontColor "FDE68A" -Bold | Out-Null
    Add-Text -Slide $slide -Text "• Sa-Token + Redis 统一登录态`n• 网关层过滤器校验 Token`n• 将用户 ID、角色、权限通过 Header 传递下游`n• AOP 自动记录操作日志，便于审计与追踪" -Left 56 -Top 374 -Width 292 -Height 82 -FontSize 11 -FontColor "CBD5E1" | Out-Null
    Add-Footer -Slide $slide -PageNo 9

    # 用户端界面
    $slide = New-Slide -Presentation $presentation -Index 10 -BackgroundColor "F6FBFF"
    Add-LightDecor -Slide $slide
    Add-TitleBlock -Slide $slide -IndexText "09" -Title "用户端界面展示" -Subtitle "系统已具备完整的前台展示链路与现代化视觉界面"
    Add-PictureCard -Slide $slide -Path $assets.Home -Left 40 -Top 148 -Width 284 -Height 132 | Out-Null
    Add-PictureCard -Slide $slide -Path $assets.Login -Left 342 -Top 148 -Width 284 -Height 132 | Out-Null
    Add-PictureCard -Slide $slide -Path $assets.Dashboard -Left 644 -Top 148 -Width 284 -Height 132 | Out-Null
    Add-PictureCard -Slide $slide -Path $assets.PersonalHealth -Left 40 -Top 304 -Width 284 -Height 132 | Out-Null
    Add-PictureCard -Slide $slide -Path $assets.PredictionForm -Left 342 -Top 304 -Width 284 -Height 132 | Out-Null
    Add-PictureCard -Slide $slide -Path $assets.WorldData -Left 644 -Top 304 -Width 284 -Height 132 | Out-Null
    Add-Footer -Slide $slide -PageNo 10

    # 预测、AI 与报告
    $slide = New-Slide -Presentation $presentation -Index 11 -BackgroundColor "FFFFFF"
    Add-LightDecor -Slide $slide
    Add-TitleBlock -Slide $slide -IndexText "10" -Title "预测分析、体检报告与 AI 助手" -Subtitle "突出项目最核心的智能分析能力与交互价值"
    Add-PictureCard -Slide $slide -Path $assets.PredictionResult -Left 36 -Top 150 -Width 286 -Height 138 | Out-Null
    Add-PictureCard -Slide $slide -Path $assets.Report -Left 338 -Top 150 -Width 286 -Height 138 | Out-Null
    Add-PictureCard -Slide $slide -Path $assets.AiChat -Left 640 -Top 150 -Width 286 -Height 138 | Out-Null
    Add-PictureCard -Slide $slide -Path $assets.Plan -Left 36 -Top 308 -Width 286 -Height 138 | Out-Null
    Add-PictureCard -Slide $slide -Path $assets.Checkup -Left 338 -Top 308 -Width 286 -Height 138 | Out-Null
    Add-RoundedRect -Slide $slide -Left 640 -Top 308 -Width 286 -Height 138 -FillColor "0F172A" | Out-Null
    Add-Text -Slide $slide -Text "AI 助手能力说明" -Left 658 -Top 326 -Width 160 -Height 20 -FontSize 16 -FontColor "5EEAD4" -Bold | Out-Null
    Add-Text -Slide $slide -Text "基于 Spring AI + 智谱 GLM-4。`n通过 Function Calling 调用本地数据库工具，可查询：`n• 最新健康数据`n• 体检报告`n• 最新预测结果`n• 近 90 天健康趋势`n• 当前健康计划`n从而输出基于真实用户数据的解释性建议。" -Left 658 -Top 358 -Width 236 -Height 96 -FontSize 10 -FontColor "E2E8F0" | Out-Null
    Add-Footer -Slide $slide -PageNo 11

    # 后台治理
    $slide = New-Slide -Presentation $presentation -Index 12 -BackgroundColor "F8FAFC"
    Add-LightDecor -Slide $slide
    Add-TitleBlock -Slide $slide -IndexText "11" -Title "后台管理与平台治理能力" -Subtitle "不仅能演示算法与可视化，还能体现完整的软件工程交付能力"
    Add-PictureCard -Slide $slide -Path $assets.UserManage -Left 36 -Top 156 -Width 276 -Height 154 | Out-Null
    Add-PictureCard -Slide $slide -Path $assets.RoleManage -Left 330 -Top 156 -Width 276 -Height 154 | Out-Null
    Add-PictureCard -Slide $slide -Path $assets.OperationLog -Left 624 -Top 156 -Width 276 -Height 154 | Out-Null
    Add-RoundedRect -Slide $slide -Left 36 -Top 332 -Width 864 -Height 120 -FillColor "FFFFFF" -LineColor "E2E8F0" | Out-Null
    Add-Text -Slide $slide -Text "治理要点" -Left 56 -Top 352 -Width 120 -Height 18 -FontSize 16 -FontColor "0F172A" -Bold | Out-Null
    Add-Text -Slide $slide -Text "• 用户、角色、权限、菜单、问卷、日志一体化管理。`n• 网关过滤器优先从 satoken / Authorization 中提取令牌，并将用户信息与权限头透传到下游服务。`n• 权限信息优先从 Redis 缓存或 Auth 服务获取，兼顾性能与一致性。`n• 操作日志采用 AOP 记录关键行为，支持问题追踪与安全审计。" -Left 56 -Top 382 -Width 820 -Height 60 -FontSize 11 -FontColor "334155" | Out-Null
    Add-Footer -Slide $slide -PageNo 12

    # 测试结果
    $slide = New-Slide -Presentation $presentation -Index 13 -BackgroundColor "FFFFFF"
    Add-LightDecor -Slide $slide
    Add-TitleBlock -Slide $slide -IndexText "12" -Title "系统测试与结果结论" -Subtitle "论文第七章围绕功能正确性、输入健壮性与高并发性能目标进行了验证"
    Add-RoundedRect -Slide $slide -Left 36 -Top 148 -Width 432 -Height 308 -FillColor "0F172A" | Out-Null
    Add-Text -Slide $slide -Text "功能测试覆盖" -Left 56 -Top 166 -Width 140 -Height 18 -FontSize 16 -FontColor "5EEAD4" -Bold | Out-Null
    Add-Text -Slide $slide -Text "• 用户注册、重复用户名校验、用户登录、错误密码、空字段登录：符合预期。`n• 健康数据管理、体检报告上传、寿命预测、AI 健康助手：核心流程均通过。`n• 用户管理、角色管理、权限管理、菜单管理、操作日志：后台模块运行正常。`n• 论文总结：系统各模块的运行表现契合需求分析与设计预期，可以进入部署阶段。" -Left 56 -Top 198 -Width 384 -Height 116 -FontSize 11 -FontColor "E2E8F0" | Out-Null
    Add-Text -Slide $slide -Text "性能关注指标" -Left 56 -Top 332 -Width 140 -Height 18 -FontSize 16 -FontColor "FDE68A" -Bold | Out-Null
    Add-Text -Slide $slide -Text "并发用户：>= 200`n平均响应时延：< 500ms`n图表查询接口：< 200ms`n缓存命中率：>= 80%`n单表查询响应：< 100ms" -Left 56 -Top 362 -Width 220 -Height 86 -FontSize 11 -FontColor "CBD5E1" | Out-Null
    $metricXs = @(512, 672)
    $metricYs = @(164, 250, 336)
    $metricItems = @(
        @{ T = "200+"; S = "并发访问目标"; C = "DBEAFE"; A = "1D4ED8" },
        @{ T = "<500ms"; S = "平均响应设计目标"; C = "CCFBF1"; A = "0F766E" },
        @{ T = "<200ms"; S = "图表接口目标"; C = "FEF3C7"; A = "B45309" },
        @{ T = "80%+"; S = "缓存命中率目标"; C = "F3E8FF"; A = "7C3AED" },
        @{ T = "<100ms"; S = "核心表查询目标"; C = "FFEDD5"; A = "C2410C" },
        @{ T = "通过"; S = "论文测试结论"; C = "DCFCE7"; A = "15803D" }
    )
    $idx = 0
    foreach ($y in $metricYs) {
        foreach ($x in $metricXs) {
            $item = $metricItems[$idx]
            Add-RoundedRect -Slide $slide -Left $x -Top $y -Width 160 -Height 68 -FillColor $item.C | Out-Null
            Add-Text -Slide $slide -Text $item.T -Left ($x + 14) -Top ($y + 10) -Width 90 -Height 22 -FontSize 18 -FontColor $item.A -Bold | Out-Null
            Add-Text -Slide $slide -Text $item.S -Left ($x + 14) -Top ($y + 38) -Width 130 -Height 18 -FontSize 10 -FontColor "334155" | Out-Null
            $idx++
        }
    }
    Add-Footer -Slide $slide -PageNo 13

    # 总结与展望
    $slide = New-Slide -Presentation $presentation -Index 14 -BackgroundColor "F6FBFF"
    Add-LightDecor -Slide $slide
    Add-TitleBlock -Slide $slide -IndexText "13" -Title "项目总结与后续优化方向" -Subtitle "既体现完整的软件系统交付，也保留了后续研究与迭代空间"
    Add-RoundedRect -Slide $slide -Left 36 -Top 150 -Width 420 -Height 286 -FillColor "FFFFFF" -LineColor "E2E8F0" | Out-Null
    Add-Text -Slide $slide -Text "项目成果总结" -Left 56 -Top 170 -Width 160 -Height 20 -FontSize 16 -FontColor "0F172A" -Bold | Out-Null
    Add-Text -Slide $slide -Text "1. 完成了基于 Java 微服务 + Vue 3 + Python AI 的完整寿命预测系统。`n2. 打通了数据采集 - 预测 - 报告 - 计划 - AI 问答的业务闭环。`n3. 建立了权限治理、日志审计、问卷管理与国家寿命数据分析模块。`n4. 实现模型持久化、样本沉淀与每日增量训练，具备持续优化基础。" -Left 56 -Top 202 -Width 376 -Height 136 -FontSize 11 -FontColor "334155" | Out-Null
    Add-RoundedRect -Slide $slide -Left 492 -Top 150 -Width 432 -Height 286 -FillColor "0F172A" | Out-Null
    Add-Text -Slide $slide -Text "后续优化方向" -Left 512 -Top 170 -Width 160 -Height 20 -FontSize 16 -FontColor "5EEAD4" -Bold | Out-Null
    Add-Text -Slide $slide -Text "• 扩充真实世界样本与长期随访数据，提高模型稳健性。`n• 引入 SHAP 等可解释性方法，增强模型解释能力。`n• 完善异常预测值裁剪与数据去重策略。`n• 持续丰富体检报告智能解析能力与医学规则库。`n• 提升科研分析、报表导出与大屏展示能力。" -Left 512 -Top 202 -Width 364 -Height 126 -FontSize 11 -FontColor "E2E8F0" | Out-Null
    Add-RoundedRect -Slide $slide -Left 512 -Top 338 -Width 178 -Height 64 -FillColor "11253E" | Out-Null
    Add-RoundedRect -Slide $slide -Left 708 -Top 338 -Width 178 -Height 64 -FillColor "102B2A" | Out-Null
    Add-Text -Slide $slide -Text "技术价值`n多语言异构微服务工程实践" -Left 528 -Top 352 -Width 150 -Height 30 -FontSize 11 -FontColor "DBEAFE" -Bold | Out-Null
    Add-Text -Slide $slide -Text "业务价值`n精准健康服务与数据驱动决策" -Left 724 -Top 352 -Width 150 -Height 30 -FontSize 11 -FontColor "D1FAE5" -Bold | Out-Null
    Add-Footer -Slide $slide -PageNo 14

    # 致谢页
    $slide = New-Slide -Presentation $presentation -Index 15 -BackgroundColor "0B1324"
    Add-DarkDecor -Slide $slide
    Add-PictureCard -Slide $slide -Path $assets.Dashboard -Left 516 -Top 102 -Width 350 -Height 194 -Rotation 2 | Out-Null
    Add-PictureCard -Slide $slide -Path $assets.WorldData -Left 562 -Top 292 -Width 300 -Height 164 -Rotation -3 | Out-Null
    Add-Text -Slide $slide -Text "答辩结束" -Left 48 -Top 136 -Width 240 -Height 42 -FontSize 32 -FontColor "F8FAFC" -Bold | Out-Null
    Add-Text -Slide $slide -Text "感谢各位老师批评指正" -Left 48 -Top 188 -Width 320 -Height 26 -FontSize 20 -FontColor "5EEAD4" -Bold | Out-Null
    Add-Text -Slide $slide -Text "基于 Java 的寿命预测系统设计与实现`n郑海波｜2022级数据科学与大数据技术07班" -Left 48 -Top 240 -Width 360 -Height 48 -FontSize 13 -FontColor "CBD5E1" | Out-Null
    Add-RoundedRect -Slide $slide -Left 48 -Top 320 -Width 316 -Height 88 -FillColor "12213B" -LineColor "1E3A5F" | Out-Null
    Add-Text -Slide $slide -Text "系统关键词`n微服务架构 / 健康数据 / 寿命预测 / AI 助手 / 可视化分析" -Left 68 -Top 342 -Width 268 -Height 38 -FontSize 12 -FontColor "E2E8F0" | Out-Null

    $presentation.SaveAs($outputPath, 24)
    Write-Output $outputPath
}
finally {
    if ($presentation -ne $null) {
        $presentation.Close()
        [void][System.Runtime.InteropServices.Marshal]::ReleaseComObject($presentation)
    }
    if ($powerPoint -ne $null) {
        $powerPoint.Quit()
        [void][System.Runtime.InteropServices.Marshal]::ReleaseComObject($powerPoint)
    }
    [GC]::Collect()
    [GC]::WaitForPendingFinalizers()
}


