export interface ToastItem {
  id: number
  message: string
  type: 'success' | 'error' | 'info'
}

const toastStyles: Record<ToastItem['type'], string> = {
  success: 'bg-emerald-600 text-white',
  error: 'bg-red-600 text-white',
  info: 'bg-slate-800 text-white',
}

export function ToastViewport({
  toasts,
  onDismiss,
}: {
  toasts: ToastItem[]
  onDismiss: (id: number) => void
}) {
  return (
    <div className="pointer-events-none fixed right-4 bottom-4 z-50 flex w-80 flex-col gap-2">
      {toasts.map((toast) => (
        <button
          key={toast.id}
          type="button"
          onClick={() => onDismiss(toast.id)}
          className={`pointer-events-auto rounded-lg px-4 py-3 text-left text-sm shadow-lg ${toastStyles[toast.type]}`}
        >
          {toast.message}
        </button>
      ))}
    </div>
  )
}
