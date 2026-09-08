export const API_BASE_URL = process.env.EXPO_PUBLIC_API_BASE_URL ?? 'http://10.0.2.2:8180';

export type Role = 'HELPER' | 'BENEFICIARY' | 'VERIFIER' | 'ORGANIZATION' | 'ADMIN';
export type NeedCategory = 'MEDICAL' | 'FOOD_SHELTER' | 'EDUCATION' | 'LEGAL' | 'LIVELIHOOD';
export type Urgency = 'LOW' | 'MEDIUM' | 'HIGH' | 'CRITICAL';
export type OnboardingStatus = 'REGISTERED' | 'PROFILE_COMPLETED' | 'KYC_PENDING' | 'ACTIVE' | 'SUSPENDED';
export type KycStatus = 'NOT_STARTED' | 'IN_REVIEW' | 'APPROVED' | 'REJECTED';
export type SessionChannel = 'SMS' | 'WHATSAPP' | 'EMAIL' | 'PUSH';

export type UserProfile = {
  id: string;
  role: Role;
  displayName: string;
  phone: string;
  email?: string;
  locality: string;
  helpAreas: string[];
  trustScore: number;
  onboardingStatus?: OnboardingStatus;
  kycStatus?: KycStatus;
  createdAt: string;
  updatedAt?: string;
};

export type Preferences = {
  userId: string;
  preferredLanguage: string;
  notificationChannels: string[];
  consentShareProfile: boolean;
  consentContact: boolean;
  consentDataProcessing: boolean;
  updatedAt: string;
};

export type Address = {
  userId: string;
  line1: string;
  line2?: string;
  city: string;
  state: string;
  postalCode: string;
  country: string;
  latitude?: number;
  longitude?: number;
  serviceRadiusKm?: number;
  updatedAt: string;
};

export type Coordinates = {
  latitude: number;
  longitude: number;
};

export type KycDocument = {
  id: string;
  userId: string;
  documentType: string;
  documentUri: string;
  status: KycStatus;
  reviewerId?: string;
  notes?: string;
  submittedAt: string;
  reviewedAt?: string;
};

export type UserSummary = {
  profile: UserProfile;
  preferences?: Preferences | null;
  address?: Address | null;
  kycDocuments: KycDocument[];
  trustSignals: unknown[];
};

export type UserSession = {
  id: string;
  userId: string;
  channel: SessionChannel;
  subject: string;
  otpVerified: boolean;
  expiresAt: string;
  createdAt: string;
};

export type NeedRequest = {
  id: string;
  beneficiaryId: string;
  category: NeedCategory;
  description: string;
  urgency: Urgency;
  locality: string;
  status: string;
  documents: string[];
  latitude?: number;
  longitude?: number;
  availableFrom?: string;
  createdAt: string;
};

export type HelperMatch = {
  helperId: string;
  displayName: string;
  score: number;
  reason: string;
};

export type ImpactSummary = {
  totalUsers: number;
  totalNeeds: number;
  verifiedNeeds: number;
  commitments: number;
  closedCases: number;
};

async function request<T>(path: string, init?: RequestInit): Promise<T> {
  const response = await fetch(`${API_BASE_URL}${path}`, {
    ...init,
    headers: {
      'Content-Type': 'application/json',
      ...(init?.headers ?? {})
    }
  });
  if (!response.ok) {
    const message = await response.text();
    throw new Error(message || `Request failed with ${response.status}`);
  }
  if (response.status === 204) {
    return undefined as T;
  }
  return response.json() as Promise<T>;
}

function profileFromSummary(response: UserProfile | UserSummary): UserProfile {
  return 'profile' in response ? response.profile : response;
}

export const api = {
  createUser: (body: {
    role: Role;
    displayName: string;
    phone: string;
    email?: string;
    locality: string;
    helpAreas?: string[];
    preferences?: {
      preferredLanguage?: string;
      notificationChannels?: string[];
      consentShareProfile: boolean;
      consentContact: boolean;
      consentDataProcessing: boolean;
    };
    address?: {
      line1: string;
      line2?: string;
      city: string;
      state: string;
      postalCode: string;
      country?: string;
      latitude?: number;
      longitude?: number;
      serviceRadiusKm?: number;
    };
  }) => request<UserSummary | UserProfile>('/api/v1/users', { method: 'POST', body: JSON.stringify(body) }).then(profileFromSummary),
  listUsers: () => request<UserProfile[]>('/api/v1/users'),
  getUser: (userId: string) => request<UserSummary>(`/api/v1/users/${userId}`),
  updatePreferences: (userId: string, body: {
    preferredLanguage?: string;
    notificationChannels?: string[];
    consentShareProfile: boolean;
    consentContact: boolean;
    consentDataProcessing: boolean;
  }) => request<Preferences>(`/api/v1/users/${userId}/preferences`, { method: 'PUT', body: JSON.stringify(body) }),
  submitKycDocument: (userId: string, body: {
    documentType: string;
    documentUri: string;
  }) => request<KycDocument>(`/api/v1/users/${userId}/kyc-documents`, { method: 'POST', body: JSON.stringify(body) }),
  createSession: (body: {
    userId: string;
    channel: SessionChannel;
    subject: string;
  }) => request<UserSession>('/api/v1/auth/sessions', { method: 'POST', body: JSON.stringify(body) }),
  listNeeds: () => request<NeedRequest[]>('/api/v1/needs'),
  createNeed: (body: {
    beneficiaryId: string;
    category: NeedCategory;
    description: string;
    urgency: Urgency;
    locality: string;
    documents?: string[];
    latitude?: number;
    longitude?: number;
    availableFrom?: string;
  }) => request<NeedRequest>('/api/v1/needs', { method: 'POST', body: JSON.stringify(body) }),
  verifyNeed: (needId: string, reviewerId: string) => request(`/api/v1/needs/${needId}/verify`, {
    method: 'POST',
    body: JSON.stringify({ status: 'APPROVED', reviewerId, notes: 'Field verified' })
  }),
  matchHelpers: (needId: string) => request<HelperMatch[]>(`/api/v1/needs/${needId}/matches`, { method: 'POST' }),
  impactSummary: () => request<ImpactSummary>('/api/v1/impact/summary'),
  registerDeviceToken: (body: { userId: string; token: string; platform: string }) =>
    request<void>('/api/v1/notifications/devices', { method: 'POST', body: JSON.stringify(body) })
};
