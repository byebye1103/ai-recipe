export type Value = string | number | null | undefined

export interface StepRow {
  id?: string | number
  stepNo?: number
  stepTitle?: Value
  stepContent?: Value
  durationSeconds?: Value
  imageUrl?: string | null
  children?: StepRow | null
}

export interface ReceiptRow {
  id?: string | number
  title?: Value
  description?: Value
  coverUrl?: string | null
  category?: Value
  difficulty?: Value
  servings?: Value
  prepTimeMinutes?: Value
  cookTimeMinutes?: Value
  tips?: Value
  status?: Value
  gmtCreate?: Value
  children?: StepRow | null
  _steps?: StepRow[]
  _stepIndex?: number
}
