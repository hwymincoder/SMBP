variable "aws_region" {
  description = "Region AWS. ap-southeast-1 (Singapore) gần Việt Nam nhất."
  type        = string
  default     = "ap-southeast-1"
}

variable "project" {
  description = "Tiền tố đặt tên tài nguyên."
  type        = string
  default     = "smbp"
}

variable "instance_type" {
  description = <<-EOT
    Loại EC2, cần ~8 GB RAM cho toàn bộ SMBP (kèm swap).
    m7i-flex.large (2 vCPU / 8 GB) nằm trong Free Tier: tài khoản gói Free tạo được, trừ vào credit.
    Tài khoản gói Paid có thể dùng t3.large (cùng cấu hình).
  EOT
  type        = string
  default     = "m7i-flex.large"
}

variable "cpu_credits" {
  description = <<-EOT
    Chế độ CPU của dòng t3. "standard": hết credit thì bị bóp CPU nhưng KHÔNG phát sinh thêm tiền.
    "unlimited": không bị bóp nhưng dùng vượt mức nền sẽ bị tính thêm tiền.
  EOT
  type        = string
  default     = "standard"

  validation {
    condition     = contains(["standard", "unlimited"], var.cpu_credits)
    error_message = "cpu_credits phải là standard hoặc unlimited."
  }
}

variable "root_volume_gb" {
  description = "Dung lượng ổ đĩa (GB). Image Docker + dữ liệu Postgres/Kafka/MinIO."
  type        = number
  default     = 30
}

variable "swap_gb" {
  description = "Dung lượng swap (GB) tạo khi khởi tạo máy, đỡ RAM lúc 10 JVM cùng khởi động."
  type        = number
  default     = 4
}

variable "ssh_public_key_path" {
  description = "Đường dẫn public key dùng để SSH vào EC2 (sinh bằng ssh-keygen, xem devops/README.md)."
  type        = string
  default     = "~/.ssh/smbp_ec2.pub"
}

variable "ssh_allowed_cidrs" {
  description = <<-EOT
    Dải IP được SSH (cổng 22). Mặc định mở cho mọi IP vì GitHub Actions SSH vào từ IP thay đổi liên tục;
    vẫn an toàn vì chỉ đăng nhập được bằng private key, mật khẩu bị tắt sẵn trên Ubuntu AMI.
  EOT
  type        = list(string)
  default     = ["0.0.0.0/0"]
}
