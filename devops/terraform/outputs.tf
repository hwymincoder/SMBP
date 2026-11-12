output "public_ip" {
  description = "IP tĩnh của server. Điền vào GitHub Secret EC2_HOST."
  value       = aws_eip.app.public_ip
}

output "web_url" {
  value = "http://${aws_eip.app.public_ip}"
}

output "ssh_command" {
  value = "ssh -i ~/.ssh/smbp_ec2 ubuntu@${aws_eip.app.public_ip}"
}

output "admin_urls" {
  description = "Trang quản trị, đăng nhập user admin (mật khẩu: cat /opt/smbp/admin-password.txt trên server)."
  value = {
    eureka   = "http://${aws_eip.app.public_ip}:8070"
    mailpit  = "http://${aws_eip.app.public_ip}:8025"
    operate  = "http://${aws_eip.app.public_ip}:8080"
    kafka_ui = "http://${aws_eip.app.public_ip}:8090"
    minio    = "http://${aws_eip.app.public_ip}:9001"
  }
}

output "admin_password_command" {
  value = "ssh -i ~/.ssh/smbp_ec2 ubuntu@${aws_eip.app.public_ip} cat /opt/smbp/admin-password.txt"
}
