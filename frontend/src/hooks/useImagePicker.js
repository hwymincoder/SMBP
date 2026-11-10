import { useCallback, useEffect, useRef, useState } from 'react'
import { validateImage } from '@/utils/media'

function useImagePicker({ max, tooManyMessage }) {
  const [images, setImages] = useState([])
  const [error, setError] = useState(null)
  const imagesRef = useRef(images)

  useEffect(() => {
    imagesRef.current = images
  }, [images])

  useEffect(() => () => imagesRef.current.forEach((image) => URL.revokeObjectURL(image.url)), [])

  const pick = (event) => {
    const files = [...event.target.files]
    event.target.value = ''
    const invalid = files.map(validateImage).find(Boolean)
    if (invalid) {
      setError(invalid)
      return
    }
    if (images.length + files.length > max) {
      setError(tooManyMessage)
      return
    }
    setError(null)
    setImages([...images, ...files.map((file) => ({ file, url: URL.createObjectURL(file) }))])
  }

  const remove = (image) => {
    URL.revokeObjectURL(image.url)
    setImages(images.filter((item) => item !== image))
  }

  const clear = useCallback(() => {
    imagesRef.current.forEach((image) => URL.revokeObjectURL(image.url))
    setImages([])
    setError(null)
  }, [])

  return { images, error, pick, remove, clear }
}

export default useImagePicker
