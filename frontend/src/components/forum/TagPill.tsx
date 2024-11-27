import { Link } from 'react-router-dom'
import type { Tag } from '../../api/types'

export function TagPill({ tag }: { tag: Tag }) {
  return (
    <Link
      to={`/?tags=${encodeURIComponent(tag.slug)}`}
      className="rounded bg-sky-100 px-2 py-0.5 text-xs font-medium text-sky-900 hover:bg-sky-200"
    >
      {tag.name}
    </Link>
  )
}
