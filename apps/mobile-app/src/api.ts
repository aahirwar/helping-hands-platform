export const API_BASE_URL = process.env.EXPO_PUBLIC_API_BASE_URL ?? 'http://10.0.2.2:8080';

export type Role = 'HELPER' | 'BENEFICIARY' | 'VERIFIER' | 'ORGANIZATION' | 'ADMIN';
export type NeedCategory = 'MEDICAL' | 'FOOD_SHELTER' | 'EDUCATION' | 'LEGAL' | 'LIVELIHOOD';
export type Urgency = 'LOW' | 'MEDIUM' | 'HIGH' | 'CRITICAL';

export type UserProfile = {
  id: string;
  role: Role;
  displayName: string;
  phone: string;
  email?: string;
  locality: string;
  helpAreas: string[];
  trustScore: number;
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
  return response.json() as Promise<T>;
}

export const api = {
  createUser: (body: {
    role: Role;
    displayName: string;
    phone: string;
    locality: string;
    helpAreas?: string[];
  }) => request<UserProfile>('/api/v1/users', { method: 'POST', body: JSON.stringify(body) }),
  listUsers: () => request<UserProfile[]>('/api/v1/users'),
  listNeeds: () => request<NeedRequest[]>('/api/v1/needs'),
  createNeed: (body: {
    beneficiaryId: string;
    category: NeedCategory;
    description: string;
    urgency: Urgency;
    locality: string;
    documents?: string[];
  }) => request<NeedRequest>('/api/v1/needs', { method: 'POST', body: JSON.stringify(body) }),
  verifyNeed: (needId: string, reviewerId: string) => request(`/api/v1/needs/${needId}/verify`, {
    method: 'POST',
    body: JSON.stringify({ status: 'APPROVED', reviewerId, notes: 'Field verified' })
  }),
  matchHelpers: (needId: string) => request<HelperMatch[]>(`/api/v1/needs/${needId}/matches`, { method: 'POST' }),
  impactSummary: () => request<ImpactSummary>('/api/v1/impact/summary')
};
