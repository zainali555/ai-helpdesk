import { label } from './labels'

export default function Badge({ value }: { value: string }) {
  return <span className={`badge badge-${value.toLowerCase()}`}>{label(value)}</span>
}
