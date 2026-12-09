import { zodResolver } from '@hookform/resolvers/zod'
import { useForm } from 'react-hook-form'
import { FormError } from '@/components/FormError'
import { Button } from '@/components/ui/button'
import { Field, FieldError, FieldLabel } from '@/components/ui/field'
import { Input } from '@/components/ui/input'
import { useUiStore } from '@/store/ui'
import { useAddManeuver } from './mutations/useAddManeuver'
import { maneuverSchema, type ManeuverInput } from './schemas'

export function AddManeuverForm({ missionId, phaseId }: { missionId: number; phaseId: number }) {
  const closeForm = useUiStore((s) => s.closeForm)
  const add = useAddManeuver(missionId, phaseId)
  const {
    register,
    handleSubmit,
    formState: { errors },
  } = useForm<ManeuverInput>({ resolver: zodResolver(maneuverSchema), defaultValues: { name: '' } })

  return (
    <form
      onSubmit={handleSubmit((input) => add.mutate(input, { onSuccess: closeForm }))}
      noValidate
      className="grid gap-3 rounded-lg border bg-paper-2 p-3"
    >
      <Field data-invalid={!!errors.name}>
        <FieldLabel htmlFor={`maneuver-name-${phaseId}`}>Maneuver name</FieldLabel>
        <Input id={`maneuver-name-${phaseId}`} placeholder="Ascent burn" autoComplete="off" autoFocus {...register('name')} />
        <FieldError errors={[errors.name]} />
      </Field>
      <FormError error={add.error} />
      <div className="flex gap-2">
        <Button type="submit" size="sm" disabled={add.isPending}>
          Add maneuver
        </Button>
        <Button type="button" size="sm" variant="ghost" onClick={closeForm}>
          Cancel
        </Button>
      </div>
    </form>
  )
}
