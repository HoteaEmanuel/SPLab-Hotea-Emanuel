import { zodResolver } from '@hookform/resolvers/zod'
import { Controller, useForm } from 'react-hook-form'
import { Button } from '@/components/ui/button'
import { Field, FieldError, FieldLabel } from '@/components/ui/field'
import { Input } from '@/components/ui/input'
import { Select, SelectContent, SelectItem, SelectTrigger, SelectValue } from '@/components/ui/select'
import { incidentSchema, type IncidentInput } from './schemas'

interface Props {
  disabled: boolean
  onSubmit: (input: IncidentInput) => Promise<unknown>
}

const optionalNumber = { setValueAs: (v: string) => (v === '' || v === undefined ? undefined : Number(v)) }

// Manual incident at the current maneuver; only meaningful while the run is under way.
export function IncidentForm({ disabled, onSubmit }: Props) {
  const {
    register,
    control,
    handleSubmit,
    reset,
    formState: { errors },
  } = useForm<IncidentInput>({
    resolver: zodResolver(incidentSchema),
    defaultValues: { severity: 'WARNING', message: '' },
  })

  return (
    <form
      noValidate
      onSubmit={handleSubmit(async (input) => {
        await onSubmit(input)
        reset()
      })}
      className="grid gap-3"
    >
      <div className="grid gap-3 sm:grid-cols-[140px_1fr]">
        <Field>
          <FieldLabel htmlFor="incident-severity">Severity</FieldLabel>
          <Controller
            control={control}
            name="severity"
            render={({ field }) => (
              <Select value={field.value} onValueChange={field.onChange} disabled={disabled}>
                <SelectTrigger id="incident-severity" className="w-full">
                  <SelectValue />
                </SelectTrigger>
                <SelectContent>
                  <SelectItem value="INFO">Info</SelectItem>
                  <SelectItem value="WARNING">Warning</SelectItem>
                  <SelectItem value="CRITICAL">Critical</SelectItem>
                </SelectContent>
              </Select>
            )}
          />
        </Field>
        <Field data-invalid={!!errors.message}>
          <FieldLabel htmlFor="incident-message">Message</FieldLabel>
          <Input id="incident-message" autoComplete="off" disabled={disabled} {...register('message')} />
          <FieldError errors={[errors.message]} />
        </Field>
      </div>
      <div className="grid gap-3 sm:grid-cols-2">
        <Field data-invalid={!!errors.fuelLossKg}>
          <FieldLabel htmlFor="incident-fuel">Fuel loss (kg, optional)</FieldLabel>
          <Input id="incident-fuel" type="number" step="any" disabled={disabled} {...register('fuelLossKg', optionalNumber)} />
          <FieldError errors={[errors.fuelLossKg]} />
        </Field>
        <Field data-invalid={!!errors.deltaVLossMps}>
          <FieldLabel htmlFor="incident-dv">Delta-v loss (m/s, optional)</FieldLabel>
          <Input id="incident-dv" type="number" step="any" disabled={disabled} {...register('deltaVLossMps', optionalNumber)} />
          <FieldError errors={[errors.deltaVLossMps]} />
        </Field>
      </div>
      <div>
        <Button type="submit" size="sm" variant="outline" disabled={disabled}>
          Inject incident
        </Button>
      </div>
    </form>
  )
}
