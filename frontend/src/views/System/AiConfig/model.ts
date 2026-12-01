export type Value = string | number | null | undefined

export interface AiConfigRow {
  id?: string | number
  configCode?: Value
  configName?: Value
  providerCode?: Value
  modelType?: Value
  modelName?: Value
  baseUrl?: Value
  apiKeyCiphertext?: Value
  apiKeyLast4?: Value
  temperature?: Value
  topP?: Value
  maxTokens?: Value
  timeoutSeconds?: Value
  extraConfig?: Value
  remark?: Value
  isDefault?: Value
  status?: Value
}
