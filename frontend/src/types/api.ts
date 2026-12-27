export interface FieldError {
  field: string
  message: string
}

export interface ApiErrorPayload {
  code: string
  message: string
  fieldErrors?: FieldError[]
  details?: Record<string, unknown>
}

export interface ApiSuccess<T> {
  success: true
  data: T
  traceId: string
  timestamp: string
}

export interface ApiFailure {
  success: false
  error: ApiErrorPayload
  traceId: string
  timestamp: string
}

export type ApiResponse<T> = ApiSuccess<T> | ApiFailure

export interface PageResponse<T> {
  content: T[]
  page: number
  size: number
  totalElements: number
  totalPages: number
}

export interface UserResponse {
  id: string
  email: string
  displayName: string
  phone?: string
  roles: ('CUSTOMER' | 'ADMIN')[]
  createdAt: string
}

export interface AuthResponse {
  accessToken: string
  tokenType: 'Bearer'
  expiresAt: string
  user: UserResponse
}

export interface LoginRequest {
  email: string
  password: string
}

export interface RegisterRequest extends LoginRequest {
  displayName: string
  phone?: string
}

export type StayMode = 'OVERNIGHT' | 'DAY_PASS'
export type ResourceKind = 'GRASS_SITE' | 'PLATFORM_SITE' | 'RV_SITE' | 'HOMESTAY_ROOM' | 'CABIN'

export interface CampgroundResponse {
  id: string
  code: string
  name: string
  timezone: 'Asia/Shanghai'
  currency: 'CNY'
}

export interface ResourceResponse {
  id: string
  resourceTypeId: string
  campgroundId: string
  code: string
  name: string
  resourceTypeName: string
  kind: ResourceKind
  capacity: number
  basePrice: string
  currency: 'CNY'
  stayModes: StayMode[]
}

export interface ResourceAvailabilityQuery {
  campgroundId: string
  stayMode: StayMode
  startAt: string
  endAt: string
  guestCount: number
  resourceKind?: ResourceKind
  page: number
  size: number
}

export interface LodgingSelection {
  resourceUnitId: string
  stayMode: StayMode
  startAt: string
  endAt: string
  guestCount: number
}

export interface PackagePart {
  id: string
  itemType: 'LODGING' | 'SKI_TICKET' | 'SKI_LESSON' | 'EQUIPMENT_RENTAL'
  quantity: number
  resourceTypeId?: string
  skiProductId?: string
  equipmentModelId?: string
}

export interface PackageOffer {
  id: string
  campgroundId: string
  code: string
  name: string
  description?: string
  stayNights: number
  pricingMode: 'DISCOUNT_RATE'
  pricingValue: string
  validFrom: string
  validTo: string
  components: PackagePart[]
}

export interface AdminPackage extends Omit<PackageOffer, 'pricingMode' | 'components' | 'description'> {
  enabled: boolean
  updatedAt: string
}

export type PackageUpdate = Omit<AdminPackage, 'id' | 'code' | 'name' | 'stayNights'>

export interface PackageSelection {
  packageOfferId: string
  components: (Partial<LodgingSelection> & {
    packageComponentId: string
    itemType: PackagePart['itemType']
    quantity: number
    skiSessionId?: string
    equipmentModelId?: string
  })[]
}

export interface PackageQuote {
  packageOfferId: string
  name: string
  subtotalBeforeDiscount: string
  depositAmount: string
  discountAmount: string
  payableAmount: string
  discountSource: 'PACKAGE' | 'MULTI_DAY'
}

export interface QuoteRequest {
  lodgingSelections: LodgingSelection[]
  packageSelections: PackageSelection[]
  skiSelections: CreateOrderRequest['skiSelections']
  liftSelections: CreateOrderRequest['liftSelections']
  equipmentSelections: CreateOrderRequest['equipmentSelections']
}

export interface DailyPriceResponse {
  serviceDate: string
  amount: string
  ruleId?: string
  explanation: string
}

export interface QuoteItemResponse extends LodgingSelection {
  resourceName: string
  unitPrice: string
  subtotal: string
  packageIndex?: number
  multiDayDiscount: string
  dailyPrices: DailyPriceResponse[]
}

export interface QuoteResponse {
  currency: 'CNY'
  totalAmount: string
  items: QuoteItemResponse[]
  packages: PackageQuote[]
  winterItems: { itemType: string; targetId: string; name: string; quantity: number; subtotal: string; multiDayDiscount: string; packageIndex?: number }[]
}

interface SessionResponse {
  id: string
  startAt: string
  endAt: string
  capacity: number
  remainingCapacity: number
  basePrice: string
  currency: 'CNY'
}

export interface SkiSessionResponse extends SessionResponse {
  productId: string
  productName: string
  productCode: string
  productKind: 'SKI_TICKET' | 'SKI_LESSON'
}

export interface LiftSlotResponse extends SessionResponse {
  liftId: string
  liftName: string
  liftCode: string
}

export interface EquipmentModelResponse {
  id: string
  campgroundId: string
  name: string
  code: string
  trackingMode: 'ASSET' | 'BULK'
  rentalPrice: string
  depositAmount: string
  currency: 'CNY'
  availableQuantity: number
  status: string
}

export interface CreateOrderRequest {
  expectedTotal: string
  contact: { name: string; phone: string }
  remark?: string
  lodgingSelections: LodgingSelection[]
  packageSelections: PackageSelection[]
  skiSelections: { skiSessionId: string; quantity: number }[]
  liftSelections: { liftSlotId: string; quantity: number }[]
  equipmentSelections: { equipmentModelId: string; startAt: string; endAt: string; quantity: number }[]
}

export type OrderStatus = 'PENDING_PAYMENT' | 'CONFIRMED' | 'IN_USE' | 'COMPLETED' | 'CANCELLED' | 'EXPIRED'
export type OrderItemStatus = 'HELD' | 'CONFIRMED' | 'IN_USE' | 'FULFILLED' | 'CANCELLED' | 'EXPIRED'
export type OrderItemType = 'LODGING' | 'SKI_TICKET' | 'SKI_LESSON' | 'LIFT_SLOT' | 'EQUIPMENT_RENTAL'

export interface AdminUnit {
  id: string
  resourceTypeId: string
  typeName: string
  code: string
  name: string
  capacity: number
  status: 'ACTIVE' | 'INACTIVE' | 'MAINTENANCE' | 'RETIRED'
}

export interface CalendarInterval {
  source: 'LODGING' | 'MAINTENANCE'
  status: 'HELD' | 'CONFIRMED' | 'IN_USE' | 'OPEN' | 'IN_PROGRESS'
  startAt?: string | null
  endAt?: string | null
  orderId?: string | null
}

export interface ResourceTypeResponse {
  id: string
  campgroundId: string
  code: string
  name: string
  kind: ResourceKind
  baseCapacity: number
  basePrice: string
  stayModes: StayMode[]
}

export interface PriceRuleInput {
  campgroundId: string
  resourceTypeId?: string | null
  stayMode?: StayMode | null
  ruleType: 'WEEKEND' | 'SEASON' | 'HOLIDAY' | 'SPECIAL_DATE' | 'MANUAL_OVERRIDE'
  operation: 'FIXED' | 'MULTIPLIER' | 'ADDITION'
  value: string
  priority: number
  validFrom: string
  validTo: string
  enabled: boolean
  description?: string | null
  weekdays: number[]
  dates: string[]
}

export interface PriceRule extends PriceRuleInput {
  id: string
}

export interface OrderSummaryResponse {
  id: string
  orderNo: string
  status: OrderStatus
  currency: 'CNY'
  totalAmount: string
  expiresAt?: string
  createdAt: string
  updatedAt: string
}

export interface OrderItemResponse {
  orderPackageId?: string
  id: string
  itemType: OrderItemType
  itemName: string
  status: OrderItemStatus
  quantity: number
  unitPrice: string
  subtotal: string
  priceExplanation?: unknown
  lodging?: { resourceUnitId: string; stayMode: StayMode; startAt: string; endAt: string; guestCount: number; occupancyStatus: string }
  ski?: { skiSessionId: string; startAt: string; endAt: string }
  lift?: { liftSlotId: string; startAt: string; endAt: string }
  equipment?: {
    modelId: string
    modelCode: string
    modelName: string
    trackingMode: 'ASSET' | 'BULK'
    rentalPeriod: { startAt: string; endAt: string }
    rentalStatus: 'RESERVED' | 'PICKED_UP' | 'RETURNED' | 'CANCELLED' | 'OVERDUE'
    quantity: number
    depositAmount: string
    assetCodes: string[]
    pickedUpAt?: string | null
    overdueAt?: string | null
    returnedAt?: string | null
  } | null
}

export interface OrderResponse extends OrderSummaryResponse {
  contact: { name: string; phone: string }
  remark?: string
  packages: (Omit<PackageQuote, 'depositAmount' | 'payableAmount' | 'discountSource'> & { id: string; code: string; pricingMode: string; pricingValue: string })[]
  items: OrderItemResponse[]
}

export interface CancelOrderResponse {
  id: string
  status: 'CANCELLED'
  refunded: boolean
  replayed: boolean
}

export type PaymentOutcome = 'SUCCESS' | 'FAILURE'
export type PaymentStatus = 'PENDING' | 'SUCCEEDED' | 'FAILED' | 'REFUNDED'

export interface VerificationCodeResponse {
  tokenId: string
  orderItemId: string
  tokenCode: string
  validFrom: string
  validUntil: string
}

export interface PaymentResponse {
  id: string
  paymentNo: string
  orderId: string
  status: PaymentStatus
  amount: string
  method: 'SIMULATED'
  paidAt?: string
  verificationCodes: VerificationCodeResponse[]
}

export interface ReportingDay {
  date: string
  orders: number
  revenue: string
  bookedNights: number
  availableNights: number
  skiBooked: number
  skiUsed: number
  liftBooked: number
  liftUsed: number
  rentalSeconds: number
  capacitySeconds: number
}

export interface VerificationRequest {
  tokenCode: string
  liftSlotId?: string
}

export interface VerificationResponse {
  verificationEventId: string
  tokenId: string
  orderItemId: string
  status: 'USED'
  result: 'ACCEPTED'
  verifiedAt: string
  liftSlotId?: string | null
  operatorId: string
}

export interface DeskRental {
  id: string
  orderId: string
  orderNo: string
  modelName: string
  trackingMode: 'BULK' | 'ASSET'
  quantity: number
  status: NonNullable<OrderItemResponse['equipment']>['rentalStatus']
  orderStatus: OrderStatus
  itemStatus: OrderItemStatus
  startAt: string
  endAt: string
  assetLabels?: string | null
}

export interface DeskAsset {
  id: string
  assetCode: string
  modelName: string
  status: 'AVAILABLE' | 'RESERVED' | 'RENTED' | 'MAINTENANCE' | 'RETIRED'
}

export interface DeskRepair {
  id: string
  assetCode: string
  modelName: string
  status: 'OPEN' | 'IN_PROGRESS' | 'COMPLETED' | 'CANCELLED'
  startAt: string
  endAt: string
  description?: string | null
  cost?: string | null
}

export interface DamageRequest {
  description: string
  cost?: string
}
export interface MaintenanceRequest extends DamageRequest {
  startAt: string
  endAt: string
}

export type StayFilter = 'ARRIVALS' | 'IN_HOUSE' | 'DEPARTURES'
export type StayAction = 'check-in' | 'check-out'
export interface StayResult {
  itemId: string
  occupancyStatus: 'IN_USE' | 'RELEASED'
}
