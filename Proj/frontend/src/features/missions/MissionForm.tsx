import { zodResolver } from '@hookform/resolvers/zod'
import { useForm } from 'react-hook-form'
import { FormError } from '@/components/FormError'
import { Button } from '@/components/ui/button'
import { Field, FieldError, FieldLabel } from '@/components/ui/field'
import { Input } from '@/components/ui/input'
import { useCreateMission } from './mutations/useCreateMission'
import { missionSchema, type MissionInput } from './schemas'

export function MissionForm() {
  const create = useCreateMission()
  const {
    register,
    handleSubmit,
    reset,
    formState: { errors },
  } = useForm<MissionInput>({ resolver: zodResolver(missionSchema) })

  const onSubmit = (input: MissionInput) => create.mutate(input, { onSuccess: () => reset() })

  return (
    <form
      onSubmit={handleSubmit(onSubmit)}
      noValidate
      className="grid gap-3 rounded-lg border bg-card p-4 sm:grid-cols-[2fr_1fr_1fr_auto] sm:items-start"
    >
      <Field data-invalid={!!errors.name}>
        <FieldLabel htmlFor="mission-name">Name</FieldLabel>
        <Input id="mission-name" placeholder="Europa orbiter" autoComplete="off" {...register('name')} />
        <FieldError errors={[errors.name]} />
      </Field>
      <Field data-invalid={!!errors.fuelCapacityKg}>
        <FieldLabel htmlFor="mission-fuel">Fuel capacity (kg)</FieldLabel>
        <Input id="mission-fuel" type="number" step="any" {...register('fuelCapacityKg', { valueAsNumber: true })} />
        <FieldError errors={[errors.fuelCapacityKg]} />
      </Field>
      <Field data-invalid={!!errors.deltaVBudgetMps}>
        <FieldLabel htmlFor="mission-dv">Delta-v budget (m/s)</FieldLabel>
        <Input id="mission-dv" type="number" step="any" {...register('deltaVBudgetMps', { valueAsNumber: true })} />
        <FieldError errors={[errors.deltaVBudgetMps]} />
      </Field>
      <Button type="submit" disabled={create.isPending} className="sm:mt-[1.65rem]">
        Create mission
      </Button>
      {create.error && (
        <div className="sm:col-span-4">
          <FormError error={create.error} />
        </div>
      )}
    </form>
  )
}
