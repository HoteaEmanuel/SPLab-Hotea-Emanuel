import { zodResolver } from '@hookform/resolvers/zod'
import { useState } from 'react'
import { Controller, useForm } from 'react-hook-form'
import { FormError } from '@/components/FormError'
import { Button } from '@/components/ui/button'
import { Field, FieldError, FieldLabel } from '@/components/ui/field'
import { Input } from '@/components/ui/input'
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from '@/components/ui/select'
import { useUiStore } from '@/store/ui'
import { useAddItem } from './mutations/useAddItem'
import { DIAGRAM_KINDS, ITEM_TYPES, itemSchema, type ItemInput, type ItemType } from './schemas'

interface Props {
  missionId: number
  maneuverId: number
}

export function AddItemForm({ missionId, maneuverId }: Props) {
  const closeForm = useUiStore((s) => s.closeForm)
  const [type, setType] = useState<ItemType>('fuel')

  return (
    <div className="grid gap-3 rounded-lg border bg-paper-2 p-3">
      <Field>
        <FieldLabel htmlFor={`item-type-${maneuverId}`}>Item type</FieldLabel>
        <Select value={type} onValueChange={(value) => setType(value as ItemType)}>
          <SelectTrigger id={`item-type-${maneuverId}`} className="w-full">
            <SelectValue />
          </SelectTrigger>
          <SelectContent>
            {ITEM_TYPES.map((t) => (
              <SelectItem key={t.value} value={t.value}>
                {t.label}
              </SelectItem>
            ))}
          </SelectContent>
        </Select>
      </Field>
      {/* key={type}: switching the type remounts the fields with a clean form and its own validation */}
      <ItemFields key={type} type={type} missionId={missionId} maneuverId={maneuverId} onDone={closeForm} />
    </div>
  )
}

function ItemFields({ type, missionId, maneuverId, onDone }: Props & { type: ItemType; onDone: () => void }) {
  const add = useAddItem(missionId, maneuverId)
  const {
    register,
    control,
    handleSubmit,
    formState: { errors },
  } = useForm<ItemInput>({ resolver: zodResolver(itemSchema), defaultValues: { type } as ItemInput })

  const number = (name: 'kg' | 'mps' | 'hours', label: string) => (
    <Field data-invalid={!!errors[name as keyof typeof errors]}>
      <FieldLabel htmlFor={`item-${name}-${maneuverId}`}>{label}</FieldLabel>
      <Input
        id={`item-${name}-${maneuverId}`}
        type="number"
        step="any"
        autoFocus
        {...register(name, { valueAsNumber: true })}
      />
      <FieldError errors={[errors[name as keyof typeof errors]]} />
    </Field>
  )

  return (
    <form onSubmit={handleSubmit((input) => add.mutate(input, { onSuccess: onDone }))} noValidate className="grid gap-3">
      {type === 'fuel' && number('kg', 'Fuel (kg)')}
      {type === 'delta_v' && number('mps', 'Delta-v (m/s)')}
      {type === 'duration' && number('hours', 'Duration (hours)')}
      {type === 'note' && (
        <Field data-invalid={!!errors['text' as keyof typeof errors]}>
          <FieldLabel htmlFor={`item-text-${maneuverId}`}>Note</FieldLabel>
          <Input id={`item-text-${maneuverId}`} autoComplete="off" autoFocus {...register('text')} />
          <FieldError errors={[errors['text' as keyof typeof errors]]} />
        </Field>
      )}
      {type === 'diagram' && (
        <>
          <Field>
            <FieldLabel htmlFor={`item-kind-${maneuverId}`}>Diagram kind</FieldLabel>
            <Controller
              control={control}
              name="kind"
              defaultValue={DIAGRAM_KINDS[0]}
              render={({ field }) => (
                <Select value={field.value} onValueChange={field.onChange}>
                  <SelectTrigger id={`item-kind-${maneuverId}`} className="w-full">
                    <SelectValue />
                  </SelectTrigger>
                  <SelectContent>
                    {DIAGRAM_KINDS.map((kind) => (
                      <SelectItem key={kind} value={kind}>
                        {kind}
                      </SelectItem>
                    ))}
                  </SelectContent>
                </Select>
              )}
            />
          </Field>
          <Field>
            <FieldLabel htmlFor={`item-caption-${maneuverId}`}>Caption (optional)</FieldLabel>
            <Input id={`item-caption-${maneuverId}`} autoComplete="off" {...register('caption')} />
          </Field>
        </>
      )}
      <FormError error={add.error} />
      <div className="flex gap-2">
        <Button type="submit" size="sm" disabled={add.isPending}>
          Add item
        </Button>
        <Button type="button" size="sm" variant="ghost" onClick={onDone}>
          Cancel
        </Button>
      </div>
    </form>
  )
}
