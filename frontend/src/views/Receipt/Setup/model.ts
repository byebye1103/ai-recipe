export type Value = string | number | null | undefined

export interface StepRow {
  id?: string | number
  receiptId?: Value
  preId?: Value
  stepNo?: Value
  stepTitle?: Value
  stepContent?: Value
  imageUrl?: string | null
  durationSeconds?: Value
  gmtCreate?: Value
}
