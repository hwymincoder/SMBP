# Một máy EC2 Ubuntu chạy Docker, nằm trong default VPC của tài khoản, có IP tĩnh (Elastic IP).
# Chỉ mở cổng 80 (web) và 22 (SSH). Mọi thứ khác chạy trong Docker network nội bộ của máy.

data "aws_vpc" "default" {
  default = true
}

# Ubuntu 24.04 LTS chính chủ Canonical, bản mới nhất.
data "aws_ami" "ubuntu" {
  most_recent = true
  owners      = ["099720109477"] # Canonical

  filter {
    name   = "name"
    values = ["ubuntu/images/hvm-ssd-gp3/ubuntu-noble-24.04-amd64-server-*"]
  }

  filter {
    name   = "virtualization-type"
    values = ["hvm"]
  }
}

resource "aws_key_pair" "deploy" {
  key_name   = "${var.project}-deploy"
  public_key = file(pathexpand(var.ssh_public_key_path))
}

resource "aws_security_group" "web" {
  name        = "${var.project}-web"
  description = "SMBP: HTTP cho nguoi dung, SSH cho deploy"
  vpc_id      = data.aws_vpc.default.id

  ingress {
    description = "HTTP"
    from_port   = 80
    to_port     = 80
    protocol    = "tcp"
    cidr_blocks = ["0.0.0.0/0"]
  }

  ingress {
    description = "HTTPS"
    from_port   = 443
    to_port     = 443
    protocol    = "tcp"
    cidr_blocks = ["0.0.0.0/0"]
  }

  ingress {
    description = "HTTPS qua HTTP/3 (QUIC)"
    from_port   = 443
    to_port     = 443
    protocol    = "udp"
    cidr_blocks = ["0.0.0.0/0"]
  }

  # Trang quan tri (Eureka, Mailpit, Operate, Kafka UI, MinIO Console), nginx bat dang nhap.
  dynamic "ingress" {
    for_each = var.admin_ports
    content {
      description = "Admin UI ${ingress.value}"
      from_port   = ingress.value
      to_port     = ingress.value
      protocol    = "tcp"
      cidr_blocks = var.admin_allowed_cidrs
    }
  }

  # Chap nhan rui ro: GitHub Actions deploy qua SSH tu IP runner thay doi nen mac dinh mo moi IP; chi dang nhap
  # bang key. Deploy tu IP co dinh thi thu hep bang bien ssh_allowed_cidrs.
  #trivy:ignore:AVD-AWS-0107
  ingress {
    description = "SSH (chi dang nhap bang key)"
    from_port   = 22
    to_port     = 22
    protocol    = "tcp"
    cidr_blocks = var.ssh_allowed_cidrs
  }

  # Chap nhan rui ro: server can ra Internet (keo image ghcr.io, Let's Encrypt, cap nhat OS, gui mail).
  #trivy:ignore:AVD-AWS-0104
  egress {
    description = "Ra Internet (keo image, cap nhat OS)"
    from_port   = 0
    to_port     = 0
    protocol    = "-1"
    cidr_blocks = ["0.0.0.0/0"]
  }
}

resource "aws_instance" "app" {
  ami                    = data.aws_ami.ubuntu.id
  instance_type          = var.instance_type
  key_name               = aws_key_pair.deploy.key_name
  vpc_security_group_ids = [aws_security_group.web.id]

  user_data = templatefile("${path.module}/user_data.sh.tftpl", {
    swap_gb = var.swap_gb
  })

  # Chỉ dòng burstable (t2/t3/t4g...) có CPU credit; m7i-flex, c7i... không nhận khối này.
  dynamic "credit_specification" {
    for_each = startswith(var.instance_type, "t") ? [1] : []
    content {
      cpu_credits = var.cpu_credits
    }
  }

  root_block_device {
    volume_type           = "gp3"
    volume_size           = var.root_volume_gb
    encrypted             = true
    delete_on_termination = true
  }

  metadata_options {
    http_tokens = "required" # IMDSv2
  }

  tags = {
    Name = "${var.project}-app"
  }

  lifecycle {
    # AMI Ubuntu mới ra thì không tạo lại máy (mất dữ liệu). Muốn đổi AMI thì taint/replace có chủ đích.
    ignore_changes = [ami, user_data]
  }
}

resource "aws_eip" "app" {
  instance = aws_instance.app.id
  domain   = "vpc"

  tags = {
    Name = "${var.project}-ip"
  }
}
