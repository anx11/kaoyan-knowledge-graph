# ============================================================
# 考研数据榜单测试数据生成脚本
# 用于填充收藏榜和好评榜数据
# ============================================================

# 服务地址可通过环境变量 API_BASE_URL 覆盖（例如 http://localhost:8080）
$baseUrl = if ($env:API_BASE_URL) { $env:API_BASE_URL.TrimEnd('/') } else { "http://localhost:8080" }

# 用户信息（从数据库查询前几个用户）
Write-Host "=== 第1步：获取用户列表 ===" -ForegroundColor Cyan
$usersResponse = Invoke-RestMethod -Uri "$baseUrl/api/user/list" -Method GET -ContentType "application/json"
$users = $usersResponse.data | Select-Object -First 5
Write-Host "获取到 $($users.Count) 个用户"
$users | ForEach-Object { Write-Host "  - ID: $($_.id), 用户名: $($_.username)" }

# 获取院校列表（从推荐接口获取）
Write-Host "`n=== 第2步：获取院校列表 ===" -ForegroundColor Cyan
$schoolsResponse = Invoke-RestMethod -Uri "$baseUrl/api/recommend?targetMajor=计算机&userScore=350" -Method GET
$schools = $schoolsResponse.data | Select-Object -First 10
Write-Host "获取到 $($schools.Count) 所院校用于测试"

# 创建评分数据
Write-Host "`n=== 第3步：创建评分数据 ===" -ForegroundColor Cyan
$ratingComments = @(
    "学校环境很好，学习氛围浓厚！",
    "导师很负责任，科研资源丰富",
    "性价比很高，推荐报考！",
    "复试公平公正，不歧视双非",
    "专业课难度适中，招生人数稳定",
    "交通便利，校园设施完善",
    "学术氛围活跃，学术交流频繁",
    "宿舍条件不错，食堂种类多",
    "科研项目多，实践机会丰富",
    "导师团队实力强，成果丰硕"
)

$ratingIndex = 0
$createdRatings = 0

foreach ($school in $schools) {
    # 每所院校让不同用户评分（1-3人）
    $numRatings = Get-Random -Minimum 1 -Maximum 4

    for ($i = 0; $i -lt $numRatings; $i++) {
        $userIndex = ($ratingIndex + $i) % $users.Count
        $user = $users[$userIndex]
        $score = Get-Random -Minimum 3 -Maximum 6  # 3-5分
        $comment = $ratingComments[(Get-Random -Minimum 0 -Maximum $ratingComments.Count)]

        $ratingData = @{
            userId = $user.id
            schoolName = $school.schoolName
            schoolCode = $school.schoolCode
            planKey = $school.planKey
            rating = $score
            comment = $comment
            ratingType = "overall"
        } | ConvertTo-Json

        try {
            $result = Invoke-RestMethod -Uri "$baseUrl/api/rating/add" -Method POST `
                -ContentType "application/json" `
                -Body $ratingData

            if ($result.code -eq 200) {
                $createdRatings++
                Write-Host "  [评分+$($createdRatings)] $($user.username) -> $($school.schoolName): $score 分" -ForegroundColor Green
            } else {
                Write-Host "  [失败] $($school.schoolName): $($result.message)" -ForegroundColor Red
            }
        } catch {
            Write-Host "  [异常] $($school.schoolName): $($_.Exception.Message)" -ForegroundColor Red
        }
    }
    $ratingIndex += $numRatings
}

Write-Host "`n成功创建 $createdRatings 条评分记录" -ForegroundColor Green

# 创建收藏数据
Write-Host "`n=== 第4步：创建收藏数据 ===" -ForegroundColor Cyan
$createdFavorites = 0

foreach ($school in $schools) {
    # 随机选择1-3个用户收藏
    $numFavorites = Get-Random -Minimum 1 -Maximum 4

    for ($i = 0; $i -lt $numFavorites; $i++) {
        $userIndex = Get-Random -Minimum 0 -Maximum $users.Count
        $user = $users[$userIndex]

        try {
            $result = Invoke-RestMethod -Uri "$baseUrl/api/favorite/toggle?userId=$($user.id)&planKey=$($school.planKey)" `
                -Method POST

            if ($result.success -and $result.isFavorite) {
                $createdFavorites++
                Write-Host "  [收藏+$($createdFavorites)] $($user.username) -> $($school.schoolName)" -ForegroundColor Yellow
            }
        } catch {
            Write-Host "  [异常] $($school.schoolName): $($_.Exception.Message)" -ForegroundColor Red
        }
    }
}

Write-Host "`n成功创建 $createdFavorites 条收藏记录" -ForegroundColor Green

# 验证结果
Write-Host "`n=== 第5步：验证榜单数据 ===" -ForegroundColor Cyan
Start-Sleep -Seconds 1

$statsResponse = Invoke-RestMethod -Uri "$baseUrl/api/stats" -Method GET
$stats = $statsResponse.data

Write-Host "好评榜 TOP 10 (共 $($stats.topRatedSchools.Count) 所):"
$stats.topRatedSchools | ForEach-Object {
    Write-Host "  $($_.schoolName): 平均 $($_.avgRating.ToString('F1')) 分 ($($_.ratingCount) 人评分)" -ForegroundColor Cyan
}

Write-Host "`n收藏榜 TOP 10 (共 $($stats.topFavoriteSchools.Count) 所):"
$stats.topFavoriteSchools | ForEach-Object {
    Write-Host "  $($_.schoolName): $($_.favoriteCount) 人收藏" -ForegroundColor Yellow
}

Write-Host "`n=== 完成！===" -ForegroundColor Green
