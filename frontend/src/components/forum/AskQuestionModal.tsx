import { useEffect, useState } from 'react'
import { getApiError, getErrorMessage } from '../../api/client'
import { createQuestion, updateQuestion } from '../../api/questions'
import { getTags } from '../../api/tags'
import type { QuestionListItem, Tag } from '../../api/types'
import { FormField } from '../common/FormField'
import { Modal } from '../common/Modal'
import { MarkdownEditor } from './MarkdownEditor'

interface AskQuestionModalProps {
  isOpen: boolean
  onClose: () => void
  onSaved: (question: QuestionListItem) => void
  initial?: QuestionListItem | null
}

interface SelectedTag {
  slug: string
  name: string
}

const DOUBT_TYPES = ['Concept', 'Homework Help', 'Lab Error', 'Exam Prep'] as const

const TEMPLATES: Record<(typeof DOUBT_TYPES)[number], string> = {
  Concept:
    '## What I understood so far\n\n...\n\n## Where I got stuck\n\n...\n\n## My current attempt\n\n```java\n// code\n```\n',
  'Homework Help':
    '## Question\n\n...\n\n## What I tried\n\n...\n\n## Where my answer differs\n\n...\n',
  'Lab Error':
    '## Goal of the lab\n\n...\n\n## Error / output I got\n\n```\npaste the error here\n```\n\n## Code I wrote\n\n```java\n// code\n```\n',
  'Exam Prep':
    '## Topic\n\n...\n\n## My answer outline\n\n...\n\n## What needs checking\n\n...\n',
}

function slugify(value: string): string {
  return value
    .trim()
    .toLowerCase()
    .replace(/\s+/g, '-')
    .replace(/[^a-z0-9-]/g, '')
    .replace(/-+/g, '-')
    .replace(/^-|-$/g, '')
}

export function AskQuestionModal({ isOpen, onClose, onSaved, initial }: AskQuestionModalProps) {
  const [title, setTitle] = useState('')
  const [bodyMd, setBodyMd] = useState('')
  const [doubtType, setDoubtType] = useState<(typeof DOUBT_TYPES)[number]>('Concept')
  const [courseCode, setCourseCode] = useState('')
  const [semester, setSemester] = useState('')
  const [existingTags, setExistingTags] = useState<Tag[]>([])
  const [selectedTags, setSelectedTags] = useState<SelectedTag[]>([])
  const [newTagInput, setNewTagInput] = useState('')
  const [fieldErrors, setFieldErrors] = useState<Record<string, string>>({})
  const [formError, setFormError] = useState<string | null>(null)
  const [submitting, setSubmitting] = useState(false)

  useEffect(() => {
    if (!isOpen) {
      return
    }
    setTitle(initial?.title ?? '')
    setBodyMd(initial?.bodyMd ?? '')
    setDoubtType('Concept')
    setCourseCode(initial?.courseCode ?? '')
    setSemester(initial?.semester ?? '')
    setSelectedTags(initial?.tags.map((tag) => ({ slug: tag.slug, name: tag.name })) ?? [])
    setNewTagInput('')
    setFieldErrors({})
    setFormError(null)
    let cancelled = false
    getTags()
      .then((tags) => {
        if (!cancelled) setExistingTags(tags)
      })
      .catch(() => {
        if (!cancelled) setExistingTags([])
      })
    return () => {
      cancelled = true
    }
  }, [isOpen, initial])

  const chooseDoubtType = (type: (typeof DOUBT_TYPES)[number]) => {
    setDoubtType(type)
    const template = TEMPLATES[type]
    if (bodyMd.trim() && bodyMd.trim() !== template.trim()) {
      if (!window.confirm('Replace the current details with this template?')) {
        return
      }
    }
    setBodyMd(template)
  }

  const toggleTag = (tag: Tag) => {
    setSelectedTags((current) =>
      current.some((item) => item.slug === tag.slug)
        ? current.filter((item) => item.slug !== tag.slug)
        : [...current, { slug: tag.slug, name: tag.name }],
    )
  }

  const removeTag = (slug: string) => {
    setSelectedTags((current) => current.filter((item) => item.slug !== slug))
  }

  const addNewTag = () => {
    const name = newTagInput.trim()
    const slug = slugify(name)
    if (!slug) {
      return
    }
    if (selectedTags.some((item) => item.slug === slug)) {
      setNewTagInput('')
      return
    }
    if (selectedTags.length >= 5) {
      setFieldErrors((current) => ({ ...current, tags: 'Select at most 5 tags' }))
      return
    }
    setSelectedTags((current) => [...current, { slug, name }])
    setNewTagInput('')
    setFieldErrors((current) => ({ ...current, tags: '' }))
  }

  const handleSubmit = async (event: React.FormEvent) => {
    event.preventDefault()
    setFieldErrors({})
    setFormError(null)
    if (selectedTags.length > 5) {
      setFieldErrors({ tags: 'Select at most 5 tags' })
      return
    }
    setSubmitting(true)
    const payload = {
      title: title.trim(),
      bodyMd,
      tags: selectedTags.map((tag) => tag.slug),
      courseCode: courseCode.trim() || undefined,
      semester: semester.trim() || undefined,
    }
    try {
      const saved = initial
        ? await updateQuestion(initial.id, payload)
        : await createQuestion(payload)
      onSaved(saved)
    } catch (error) {
      const apiError = getApiError(error)
      if (apiError?.fieldErrors && Object.keys(apiError.fieldErrors).length > 0) {
        setFieldErrors(apiError.fieldErrors)
      } else {
        setFormError(getErrorMessage(error, 'Could not save this question'))
      }
    } finally {
      setSubmitting(false)
    }
  }

  return (
    <Modal isOpen={isOpen} onClose={onClose} title={initial ? 'Edit question' : 'Ask a question'}>
      <form onSubmit={handleSubmit} className="space-y-4">
        <FormField label="Title" htmlFor="question-title" error={fieldErrors.title}>
          <input
            id="question-title"
            type="text"
            value={title}
            onChange={(event) => setTitle(event.target.value)}
            placeholder="e.g. How does inorder traversal work in a BST?"
            className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm outline-none focus:border-blue-500"
          />
        </FormField>

        <div>
          <span className="mb-1 block text-sm font-medium text-slate-700">Doubt type</span>
          <div className="flex flex-wrap gap-2">
            {DOUBT_TYPES.map((type) => (
              <button
                key={type}
                type="button"
                onClick={() => chooseDoubtType(type)}
                className={
                  doubtType === type
                    ? 'rounded-full bg-orange-600 px-3 py-1 text-sm font-medium text-white'
                    : 'rounded-full border border-slate-300 bg-white px-3 py-1 text-sm text-slate-700 hover:border-orange-400'
                }
              >
                {type}
              </button>
            ))}
          </div>
          <p className="mt-1 text-xs text-slate-500">
            Picking a type inserts a starter template into Details.
          </p>
        </div>

        <div className="grid gap-3 sm:grid-cols-2">
          <FormField label="Course code (optional)" htmlFor="question-course">
            <input
              id="question-course"
              type="text"
              value={courseCode}
              onChange={(event) => setCourseCode(event.target.value)}
              placeholder="e.g. CS301"
              className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm outline-none focus:border-blue-500"
            />
          </FormField>
          <FormField label="Semester (optional)" htmlFor="question-semester">
            <input
              id="question-semester"
              type="text"
              value={semester}
              onChange={(event) => setSemester(event.target.value)}
              placeholder="e.g. Sem 5"
              className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm outline-none focus:border-blue-500"
            />
          </FormField>
        </div>

        <div>
          <MarkdownEditor value={bodyMd} onChange={setBodyMd} label="Details" />
          {fieldErrors.bodyMd && (
            <p className="mt-1 text-sm text-red-600">{fieldErrors.bodyMd}</p>
          )}
        </div>

        <div>
          <span className="mb-1 block text-sm font-medium text-slate-700">
            Subjects (max 5)
          </span>
          <div className="flex flex-wrap gap-2">
            {existingTags.map((tag) => {
              const active = selectedTags.some((item) => item.slug === tag.slug)
              return (
                <button
                  key={tag.id}
                  type="button"
                  onClick={() => toggleTag(tag)}
                  className={
                    active
                      ? 'rounded-full bg-blue-600 px-3 py-1 text-sm font-medium text-white'
                      : 'rounded-full border border-slate-300 bg-white px-3 py-1 text-sm text-slate-700 hover:border-blue-400'
                  }
                >
                  {tag.name}
                </button>
              )
            })}
          </div>

          {selectedTags.length > 0 && (
            <div className="mt-3 flex flex-wrap gap-2">
              {selectedTags.map((tag) => (
                <span
                  key={tag.slug}
                  className="inline-flex items-center gap-1 rounded-full bg-blue-100 px-2.5 py-1 text-xs font-medium text-blue-800"
                >
                  {tag.name}
                  <button
                    type="button"
                    aria-label={`Remove ${tag.name}`}
                    onClick={() => removeTag(tag.slug)}
                    className="font-bold hover:text-blue-950"
                  >
                    ×
                  </button>
                </span>
              ))}
            </div>
          )}

          <div className="mt-3 flex gap-2">
            <input
              type="text"
              value={newTagInput}
              onChange={(event) => setNewTagInput(event.target.value)}
              onKeyDown={(event) => {
                if (event.key === 'Enter') {
                  event.preventDefault()
                  addNewTag()
                }
              }}
              placeholder="Add a new subject, e.g. os-lab"
              className="w-full rounded-lg border border-slate-300 px-3 py-2 text-sm outline-none focus:border-blue-500"
            />
            <button
              type="button"
              onClick={addNewTag}
              className="shrink-0 rounded-lg border border-slate-300 bg-white px-4 py-2 text-sm font-medium text-slate-700 hover:border-blue-400"
            >
              Add tag
            </button>
          </div>
          {fieldErrors.tags && <p className="mt-1 text-sm text-red-600">{fieldErrors.tags}</p>}
        </div>

        {formError && (
          <p className="rounded-lg bg-red-50 px-3 py-2 text-sm text-red-700">{formError}</p>
        )}

        <div className="flex justify-end gap-2">
          <button
            type="button"
            onClick={onClose}
            className="rounded-lg border border-slate-300 bg-white px-4 py-2 text-sm font-medium text-slate-700"
          >
            Cancel
          </button>
          <button
            type="submit"
            disabled={submitting || !title.trim() || !bodyMd.trim()}
            className="rounded-lg bg-blue-600 px-4 py-2 text-sm font-semibold text-white hover:bg-blue-700 disabled:opacity-50"
          >
            {submitting ? 'Saving…' : initial ? 'Save changes' : 'Ask question'}
          </button>
        </div>
      </form>
    </Modal>
  )
}
