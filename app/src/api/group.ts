import { request } from './request.ts'
import type { RequestFeedbackOptions } from './request'
import type * as T from '@/types/api/group'

const path = (id: string) => '/groups/' + encodeURIComponent(id)
const invitePath = (code: string) => '/group-invitations/' + encodeURIComponent(code)
export const getGroups = (query: T.GetGroupsRequest = {}, options: RequestFeedbackOptions = {}) => request<T.GetGroupsResponse>('/groups', { ...options, query })
export const createGroup = (body: T.CreateGroupRequest) => request<T.CreateGroupResponse>('/groups', { method: 'POST', data: body })
export const getGroup = ({ groupId }: T.GetGroupRequest, options: RequestFeedbackOptions = {}) => request<T.GetGroupResponse>(path(groupId), options)
export const previewInvite = ({ invitationCode }: T.PreviewInviteRequest) => request<T.PreviewInviteResponse>(invitePath(invitationCode))
export const joinGroup = ({ invitationCode }: T.JoinGroupRequest) => request<T.JoinGroupResponse>(invitePath(invitationCode) + '/join', { method: 'POST' })
export const setGroupItem = ({ groupId, variantId, quantity }: T.SetGroupItemRequest) => request<T.SetGroupItemResponse>(path(groupId) + '/items/' + encodeURIComponent(variantId), { method: 'PUT', data: { quantity } })
export const leaveGroup = ({ groupId }: T.LeaveGroupRequest) => request<T.LeaveGroupResponse>(path(groupId) + '/membership', { method: 'DELETE' })
export const cancelGroup = ({ groupId }: T.CancelGroupRequest) => request<T.CancelGroupResponse>(path(groupId) + '/cancel', { method: 'POST' })
