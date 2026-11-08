import { Input } from '@/components/ui/input'

function FormField({ label, id, ...props }) {
  return (
    <div>
      <label htmlFor={id} className="mb-1 block text-sm font-medium text-ink">{label}</label>
      <Input id={id} name={id} {...props} />
    </div>
  )
}

export default FormField
