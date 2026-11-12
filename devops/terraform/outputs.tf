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

output "ssh_tunnel_command" {
  description = "Mở Eureka (8070), Mailpit (8025), Operate (8080), MinIO Console (9001) trên máy bạn qua SSH."
  value       = "ssh -i ~/.ssh/smbp_ec2 -N -L 8070:localhost:8070 -L 8025:localhost:8025 -L 8080:localhost:8080 -L 9001:localhost:9001 ubuntu@${aws_eip.app.public_ip}"
}
