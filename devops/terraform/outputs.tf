output "public_ip" {
  description = "IP tĩnh của server. Điền vào GitHub Secret EC2_HOST."
  value       = aws_eip.app.public_ip
}

output "web_url" {
  description = "HTTPS qua sslip.io (khi chưa đặt GitHub Secret SITE_DOMAIN)."
  value       = "https://${replace(aws_eip.app.public_ip, ".", "-")}.sslip.io"
}

output "ssh_command" {
  value = "ssh -i ~/.ssh/smbp_ec2 ubuntu@${aws_eip.app.public_ip}"
}

output "admin_urls" {
  description = "Trang quản trị, đăng nhập user admin (mật khẩu: cat /opt/smbp/admin-password.txt trên server)."
  value = {
    eureka   = "https://${replace(aws_eip.app.public_ip, ".", "-")}.sslip.io:8070"
    mailpit  = "https://${replace(aws_eip.app.public_ip, ".", "-")}.sslip.io:8025"
    operate  = "https://${replace(aws_eip.app.public_ip, ".", "-")}.sslip.io:8080"
    kafka_ui = "https://${replace(aws_eip.app.public_ip, ".", "-")}.sslip.io:8090"
    minio    = "https://${replace(aws_eip.app.public_ip, ".", "-")}.sslip.io:9001"
  }
}

output "admin_password_command" {
  value = "ssh -i ~/.ssh/smbp_ec2 ubuntu@${aws_eip.app.public_ip} cat /opt/smbp/admin-password.txt"
}
