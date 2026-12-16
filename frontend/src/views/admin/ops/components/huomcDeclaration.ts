type AmountInput = string | number

export interface DeclarationItem {
  boxNo: string
  cnName: string
  enName: string
  quantity: AmountInput
  unitPrice: AmountInput
  declaredUnitPrice: AmountInput
  weight: AmountInput
  hsCode: string
  material: string
  isBattery: boolean
  isMagnet: boolean
  isLiquid: boolean
  isPowder: boolean
}

export interface HuomcDeclaration {
  receiverName: string
  receiverPhone: string
  countryCode: string
  province: string
  city: string
  district: string
  postCode: string
  address: string
  invoiceCurrencyCode: string
  declaredInvoiceCurrencyCode: string
  items: DeclarationItem[]
}

export function emptyDeclarationItem(): DeclarationItem {
  return {
    boxNo: '', cnName: '', enName: '', quantity: '', unitPrice: '', declaredUnitPrice: '', weight: '',
    hsCode: '', material: '', isBattery: false, isMagnet: false, isLiquid: false, isPowder: false,
  }
}

export function initDeclaration(source?: Partial<HuomcDeclaration>): HuomcDeclaration {
  return {
    receiverName: '', receiverPhone: '', countryCode: '', province: '', city: '', district: '', postCode: '',
    address: '', invoiceCurrencyCode: '', declaredInvoiceCurrencyCode: '', ...source,
    items: source?.items?.length ? source.items.map(item => ({ ...emptyDeclarationItem(), ...item })) : [emptyDeclarationItem()],
  }
}

export function declarationPayload(details: HuomcDeclaration) {
  return {
    ...details,
    countryCode: details.countryCode.trim().toUpperCase(),
    invoiceCurrencyCode: details.invoiceCurrencyCode.trim().toUpperCase(),
    declaredInvoiceCurrencyCode: details.declaredInvoiceCurrencyCode?.trim().toUpperCase() || undefined,
    items: details.items.map(item => ({
      ...item,
      quantity: String(item.quantity),
      unitPrice: String(item.unitPrice),
      declaredUnitPrice: String(item.declaredUnitPrice),
      weight: item.weight === '' || item.weight == null ? undefined : String(item.weight),
    })),
  }
}
