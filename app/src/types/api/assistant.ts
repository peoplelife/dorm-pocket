import type { Id, PageResult } from './common'

export type AssistantReplyType = 'recommendation' | 'clarification' | 'no_match' | 'information' | 'unsupported'
export type AssistantBudgetBasis = 'items' | 'additional_items' | 'estimated_total'
export interface AssistantRecommendationItem {
  productId: Id
  variantId: Id
  productName: string
  variantName: string
  coverImageUrl: string
  quantity: number
  unitPriceCents: number
  lineAmountCents: number
  availableQuantity: number
  reason: string
}
export interface AssistantRecommendation {
  mode: 'recommend' | 'top_up'
  budgetCents: number | null
  budgetBasis: AssistantBudgetBasis | null
  items: AssistantRecommendationItem[]
  baseCartItems: { variantId: Id; quantity: number; selected: boolean }[]
  baseItemsAmountCents: number
  addedItemsAmountCents: number
  estimatedItemsAmountCents: number
  estimatedDeliveryFeeCents: number
  estimatedTotalCents: number
  freeDeliveryThresholdCents: number | null
  remainingForFreeDeliveryCents: number | null
}
export interface AssistantMessageRequest {
  conversationId?: string | null
  text: string
}
export interface AssistantMessageResponse {
  conversationId: string
  messageId: string
  expiresAt: string
  replyType: AssistantReplyType
  text: string
  recommendation: AssistantRecommendation | null
}
export interface AssistantConversation {
  conversationId: string
  title: string
  createdAt: string
  updatedAt: string
}
export interface AssistantHistoryMessage {
  messageId: string
  role: 'user' | 'assistant'
  text: string
  createdAt: string
  replyType: AssistantReplyType | null
  recommendation: AssistantRecommendation | null
}
export interface AssistantMessagePage extends PageResult<AssistantHistoryMessage> { conversationId: string }
export type AssistantStreamEvent =
  | { event: 'start'; data: { conversationId: string; messageId: string } }
  | { event: 'status' | 'delta'; data: { text: string } }
  | { event: 'done'; data: AssistantMessageResponse }
export type AssistantEventName = 'assistant_open' | 'assistant_message_submit' | 'assistant_product_open' | 'assistant_cart_open' | 'assistant_conversation_clear'
export interface AssistantEvent {
  eventId: string
  eventName: AssistantEventName
  occurredAt: string
  conversationId: string | null
  messageId: string | null
  source: 'avatar' | 'bubble' | 'single' | 'group' | null
  productId: Id | null
  variantId: Id | null
}
