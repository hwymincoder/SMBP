# Smoke test luồng comment với token THẬT: đăng ký 2 user (Alice, Bob) -> lấy OTP trong Mailpit -> xác minh -> đăng nhập
# -> gọi C-01..C-07. Cần đang chạy: Postgres, Redis, Kafka, Mailpit (Docker) + user-service, notification-service,
# comment-service. Xem hướng dẫn chạy trong services/comment-service/README hoặc docs/RUNNING.md.
#
#   powershell -ExecutionPolicy Bypass -File services/comment-service/scripts/smoke-test.ps1
#
# Chỉ dùng cho môi trường DEV: tạo user rác *@test.local mỗi lần chạy.

param(
	[string]$UserService = 'http://localhost:8001',
	[string]$CommentService = 'http://localhost:8005',
	[string]$Mailpit = 'http://localhost:8025'
)

$ErrorActionPreference = 'Stop'

# Gọi API, trả về @{ Status; Body } cho cả thành công lẫn lỗi (PowerShell 5.1 không tự đọc body của response lỗi).
function Call([string]$Method, [string]$Url, [string]$Token, $Body) {
	$headers = @{}
	if ($Token) { $headers.Authorization = "Bearer $Token" }
	$json = if ($null -ne $Body) { $Body | ConvertTo-Json -Depth 6 } else { $null }
	try {
		$resp = Invoke-WebRequest -UseBasicParsing -Method $Method -Uri $Url -Headers $headers `
			-ContentType 'application/json; charset=utf-8' -Body $json
		# Tự giải mã UTF-8: Spring trả "application/json" không kèm charset, PowerShell 5.1 lại mặc định ISO-8859-1.
		$text = [System.Text.Encoding]::UTF8.GetString($resp.RawContentStream.ToArray())
		$parsed = if ($text) { $text | ConvertFrom-Json } else { $null }
		return @{ Status = [int]$resp.StatusCode; Body = $parsed }
	}
	catch [System.Net.WebException] {
		$r = $_.Exception.Response
		if ($null -eq $r) { throw }
		# Có lúc PowerShell đã đọc body lỗi vào ErrorDetails, stream khi đó rỗng.
		$text = if ($_.ErrorDetails.Message) { $_.ErrorDetails.Message }
			else { (New-Object System.IO.StreamReader($r.GetResponseStream(), [System.Text.Encoding]::UTF8)).ReadToEnd() }
		$parsed = if ($text) { $text | ConvertFrom-Json } else { $null }
		return @{ Status = [int]$r.StatusCode; Body = $parsed }
	}
}

function Check([string]$Name, $Actual, $Expected) {
	if ("$Actual" -eq "$Expected") { Write-Host "  [OK]   $Name = $Actual" -ForegroundColor Green }
	else { Write-Host "  [FAIL] $Name = $Actual (expected $Expected)" -ForegroundColor Red; $script:failed++ }
}

function New-VerifiedUser([string]$Email, [string]$Name) {
	$password = 'Password123'
	$r = Call Post "$UserService/users/register" $null @{ email = $Email; password = $password; displayName = $Name }
	if ($r.Status -ne 201) { throw "register $Email -> $($r.Status) $($r.Body | ConvertTo-Json -Compress)" }
	# notification-service gửi OTP qua Kafka -> SMTP Mailpit; chờ tối đa 15 giây.
	$otp = $null
	for ($i = 0; $i -lt 15 -and -not $otp; $i++) {
		Start-Sleep -Seconds 1
		$found = Invoke-RestMethod "$Mailpit/api/v1/search?query=to:$Email"
		if ($found.messages.Count -gt 0) {
			$text = (Invoke-RestMethod "$Mailpit/api/v1/message/$($found.messages[0].ID)").Text
			$otp = [regex]::Match($text, '\b\d{6}\b').Value
		}
	}
	if (-not $otp) { throw "không thấy email OTP cho $Email trong Mailpit (notification-service có đang chạy?)" }
	$r = Call Post "$UserService/users/verify-email" $null @{ email = $Email; otp = $otp }
	if ($r.Status -ne 204) { throw "verify-email $Email -> $($r.Status)" }
	$login = Call Post "$UserService/users/login" $null @{ email = $Email; password = $password }
	$me = Call Get "$UserService/users/me" $login.Body.accessToken $null
	Write-Host "  $Name : $Email (OTP $otp) id=$($me.Body.id)"
	return @{ Token = $login.Body.accessToken; Id = $me.Body.id }
}

$failed = 0
$suffix = Get-Random
$post = [guid]::NewGuid().ToString()

Write-Host "`n== Chuẩn bị user và token" -ForegroundColor Cyan
$alice = New-VerifiedUser "alice$suffix@test.local" 'Alice'
$bob = New-VerifiedUser "bob$suffix@test.local" 'Bob'
Write-Host "  postId dùng để test: $post"

Write-Host "`n== C-01 Comment on post (ảnh + @mention)" -ForegroundColor Cyan
$r = Call Post "$CommentService/api/v1/posts/$post/comments" $alice.Token @{
	content = 'Bài viết hay quá @Bob'
	mentionedUserIds = @($bob.Id)
	media = @(@{ mediaId = [guid]::NewGuid().ToString(); url = 'https://picsum.photos/200'; width = 200; height = 200 })
}
Check 'status' $r.Status 201
Check 'authorId lấy từ token' $r.Body.authorId $alice.Id
Check 'mention' ($r.Body.mentionedUserIds -join ',') $bob.Id
Check 'số ảnh' $r.Body.media.Count 1
$root = $r.Body.id

Write-Host "`n== C-02 Reply to comment" -ForegroundColor Cyan
$r = Call Post "$CommentService/api/v1/comments/$root/replies" $bob.Token @{ content = 'Cảm ơn bạn!' }
Check 'status' $r.Status 201
Check 'parentId' $r.Body.parentId $root
$reply = $r.Body.id
$r = Call Post "$CommentService/api/v1/comments/$reply/replies" $alice.Token @{ content = 'reply cấp 2' }
Check 'reply vào reply' "$($r.Status) $($r.Body.code)" '400 REPLY_DEPTH_EXCEEDED'

Write-Host "`n== C-03 List comments of post (cursor)" -ForegroundColor Cyan
Call Post "$CommentService/api/v1/posts/$post/comments" $bob.Token @{ content = 'Comment thứ hai' } | Out-Null
Call Post "$CommentService/api/v1/posts/$post/comments" $alice.Token @{ content = 'Comment thứ ba' } | Out-Null
$p1 = Call Get "$CommentService/api/v1/posts/$post/comments?limit=2" $bob.Token $null
Check 'trang 1: số comment gốc' $p1.Body.items.Count 2
Check 'cũ nhất đứng đầu' $p1.Body.items[0].id $root
Check 'replyCount của comment đầu' $p1.Body.items[0].replyCount 1
$p2 = Call Get "$CommentService/api/v1/posts/$post/comments?limit=2&cursor=$($p1.Body.nextCursor)" $bob.Token $null
Check 'trang 2: số comment gốc' $p2.Body.items.Count 1
Check 'hết trang (nextCursor null)' ($null -eq $p2.Body.nextCursor) $true

Write-Host "`n== C-04 List replies" -ForegroundColor Cyan
$r = Call Get "$CommentService/api/v1/comments/$root/replies" $alice.Token $null
Check 'số reply' $r.Body.items.Count 1
Check 'nội dung reply' $r.Body.items[0].content 'Cảm ơn bạn!'

Write-Host "`n== C-05 Edit comment (chỉ tác giả)" -ForegroundColor Cyan
$r = Call Put "$CommentService/api/v1/comments/$root" $bob.Token @{ content = 'hack' }
Check 'Bob sửa comment của Alice' "$($r.Status) $($r.Body.code)" '403 NOT_COMMENT_AUTHOR'
$r = Call Put "$CommentService/api/v1/comments/$root" $alice.Token @{ content = 'Bài viết rất hay'; mentionedUserIds = @($bob.Id) }
Check 'Alice sửa' $r.Status 200
Check 'edited' $r.Body.edited $true

Write-Host "`n== C-07 Count comments" -ForegroundColor Cyan
$r = Call Get "$CommentService/api/v1/posts/$post/comments/count" $alice.Token $null
Check 'count (3 gốc + 1 reply)' $r.Body.count 4

Write-Host "`n== C-06 Delete comment (xoá mềm)" -ForegroundColor Cyan
$r = Call Delete "$CommentService/api/v1/comments/$root" $bob.Token $null
Check 'Bob xoá comment của Alice' $r.Status 403
$r = Call Delete "$CommentService/api/v1/comments/$root" $alice.Token $null
Check 'Alice xoá' $r.Status 204
$r = Call Get "$CommentService/api/v1/posts/$post/comments" $alice.Token $null
Check 'comment đã xoá vẫn hiện làm placeholder (vì còn reply)' $r.Body.items[0].deleted $true
Check 'placeholder không lộ nội dung' ($null -eq $r.Body.items[0].content) $true
$r = Call Get "$CommentService/api/v1/posts/$post/comments/count" $alice.Token $null
Check 'count sau khi xoá' $r.Body.count 3

Write-Host "`n== Bảo mật" -ForegroundColor Cyan
$r = Call Get "$CommentService/api/v1/posts/$post/comments" $null $null
Check 'không có token' "$($r.Status) $($r.Body.code)" '401 UNAUTHORIZED'
$r = Call Get "$CommentService/api/v1/posts/$post/comments" 'abc.def.ghi' $null
Check 'token rác' $r.Status 401

Write-Host ""
if ($failed -eq 0) { Write-Host "TẤT CẢ ĐỀU OK. postId = $post" -ForegroundColor Green }
else { Write-Host "$failed kiểm tra THẤT BẠI" -ForegroundColor Red; exit 1 }
