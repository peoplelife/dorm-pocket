export interface ShopAddress {
  id: string
  label: string
  contact: string
  detail: string
}

export interface OrderLine {
  id: string
  name: string
  specName: string
  coverImageUrl: string
  priceCents: number
  priceUnavailable?: boolean
  quantity: number
  member?: string
  availability?: 'available' | 'sold_out' | 'unavailable'
}

