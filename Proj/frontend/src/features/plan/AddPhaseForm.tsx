import { zodResolver } from '@hookform/resolvers/zod'
import { Controller, useForm } from 'react-hook-form'
import { FormError } from '@/components/FormError'
import { Button } from '@/components/ui/button'
import { Field, FieldError, FieldLabel } from '@/components/ui/field'
import { Input } from '@/components/ui/input'
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from '@/components/ui/select'
import { useUiStore } from '@/store/ui'
import { useAddPhase } from './mutations/useAddPhase'
import { useLocations } from './queries/useLocations'
import { phaseSchema, type PhaseInput } from './schemas'

export function AddPhaseForm({ missionId }: { missionId: number }) {
  const closeForm = useUiStore((s) => s.closeForm)
  const add = useAddPhase(missionId)
  const { data: locations = [] } = useLocations()
  const {
    register,
    control,
    handleSubmit,
    formState: { errors },
  } = useForm<PhaseInput>({ resolver: zodResolver(phaseSchema), defaultValues: { name: '', from: '', to: '' } })

  const locationSelect = (name: 'from' | 'to', label: string) => (
    <Field data-invalid={!!errors[name]}>
      <FieldLabel htmlFor={`phase-${name}`}>{label}</FieldLabel>
      <Controller
        control={control}
        name={name}
        render={({ field }) => (
          <Select value={field.value} onValueChange={field.onChange}>
            <SelectTrigger id={`phase-${name}`} className="w-full">
              <SelectValue placeholder="Choose..." />
            </SelectTrigger>
            <SelectContent>
              {locations.map((location) => (
                <SelectItem key={location.code} value={location.code}>
                  {location.label}
                </SelectItem>
              ))}
            </SelectContent>
          </Select>
        )}
      />
      <FieldError errors={[errors[name]]} />
    </Field>
  )

  return (
    <form
      onSubmit={handleSubmit((input) => add.mutate(input, { onSuccess: closeForm }))}
      noValidate
      className="grid gap-3 rounded-lg border bg-paper-2 p-3"
    >
      <Field data-invalid={!!errors.name}>
        <FieldLabel htmlFor="phase-name">Phase name</FieldLabel>
        <Input id="phase-name" placeholder="Launch" autoComplete="off" autoFocus {...register('name')} />
        <FieldError errors={[errors.name]} />
      </Field>
      <div className="grid gap-3 sm:grid-cols-2">
        {locationSelect('from', 'From')}
        {locationSelect('to', 'To')}
      </div>
      <FormError error={add.error} />
      <div className="flex gap-2">
        <Button type="submit" size="sm" disabled={add.isPending}>
          Add phase
        </Button>
        <Button type="button" size="sm" variant="ghost" onClick={closeForm}>
          Cancel
        </Button>
      </div>
    </form>
  )
}
