export const MAX_IMAGE_BYTES = 10 * 1024 * 1024
export const MAX_POST_IMAGES = 10
export const MAX_COMMENT_IMAGES = 4
export const IMAGE_TYPES = ['image/jpeg', 'image/png', 'image/webp']

export function validateImage(file) {
  if (!IMAGE_TYPES.includes(file.type)) {
    return 'Chỉ hỗ trợ ảnh JPG, PNG hoặc WEBP.'
  }
  if (file.size > MAX_IMAGE_BYTES) {
    return 'Ảnh không được lớn hơn 10 MB.'
  }
  return null
}
