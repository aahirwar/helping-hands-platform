import { StatusBar } from 'expo-status-bar';
import * as Location from 'expo-location';
import * as Notifications from 'expo-notifications';
import Constants from 'expo-constants';
import { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import {
  ActivityIndicator,
  Alert,
  FlatList,
  Image,
  Pressable,
  Platform,
  SafeAreaView,
  ScrollView,
  StyleSheet,
  Text,
  TextInput,
  View
} from 'react-native';
import { Ionicons } from '@expo/vector-icons';
import MapView, { MapPressEvent, Marker, PROVIDER_GOOGLE, Region } from 'react-native-maps';
import { api, Coordinates, HelperMatch, ImpactSummary, NeedCategory, NeedRequest, Role, Urgency, UserProfile } from './src/api';

Notifications.setNotificationHandler({
  handleNotification: async () => ({
    shouldShowBanner: true,
    shouldShowList: true,
    shouldPlaySound: true,
    shouldSetBadge: false
  })
});

const categories: NeedCategory[] = ['MEDICAL', 'FOOD_SHELTER', 'EDUCATION', 'LEGAL', 'LIVELIHOOD'];
const urgencies: Urgency[] = ['LOW', 'MEDIUM', 'HIGH', 'CRITICAL'];
const emailPattern = /^[^\s@]+@[^\s@]+\.[^\s@]+$/;
const defaultRegion: Region = {
  latitude: 12.9716,
  longitude: 77.5946,
  latitudeDelta: 0.08,
  longitudeDelta: 0.08
};

type LocationSelection = Coordinates & {
  locality?: string;
  line1?: string;
  city?: string;
  state?: string;
  postalCode?: string;
  country?: string;
};

export default function App() {
  const [activeTab, setActiveTab] = useState<'home' | 'request' | 'needs' | 'impact'>('home');
  const [loading, setLoading] = useState(false);
  const [currentUser, setCurrentUser] = useState<UserProfile | null>(null);
  const [needs, setNeeds] = useState<NeedRequest[]>([]);
  const [matches, setMatches] = useState<Record<string, HelperMatch[]>>({});
  const [impact, setImpact] = useState<ImpactSummary | null>(null);

  const refresh = useCallback(async () => {
    setLoading(true);
    try {
      const [nextNeeds, nextImpact] = await Promise.all([api.listNeeds(), api.impactSummary()]);
      setNeeds(nextNeeds);
      setImpact(nextImpact);
    } catch (error) {
      Alert.alert('Unable to sync', error instanceof Error ? error.message : 'Check the API gateway connection.');
    } finally {
      setLoading(false);
    }
  }, []);

  useEffect(() => {
    refresh();
  }, [refresh]);

  useEffect(() => {
    if (!currentUser || Platform.OS === 'web') {
      return;
    }
    registerForPushNotifications(currentUser.id).catch(() => {
      // Push registration is best-effort; the app remains usable without it.
    });
  }, [currentUser]);

  const tabs = useMemo(() => [
    { id: 'home' as const, icon: 'home-outline' as const, label: 'Home' },
    { id: 'request' as const, icon: 'add-circle-outline' as const, label: 'Request' },
    { id: 'needs' as const, icon: 'list-outline' as const, label: 'Needs' },
    { id: 'impact' as const, icon: 'stats-chart-outline' as const, label: 'Impact' }
  ], []);

  return (
    <SafeAreaView style={styles.screen}>
      <StatusBar style="dark" />
      <View style={styles.header}>
        <View style={styles.headerTitleRow}>
          <Image source={require('./assets/images/logo.png')} style={styles.logo} resizeMode="contain" />
          <View>
            <Text style={styles.title}>Helping Hands</Text>
            <Text style={styles.subtitle}>Aid coordination</Text>
          </View>
        </View>
        <Pressable style={styles.iconButton} onPress={refresh} disabled={loading}>
          {loading ? <ActivityIndicator color="#17403b" /> : <Ionicons name="refresh" size={22} color="#17403b" />}
        </Pressable>
      </View>

      <View style={styles.content}>
        {activeTab === 'home' && <HomeScreen currentUser={currentUser} onUserChanged={setCurrentUser} onLogout={() => setCurrentUser(null)} />}
        {activeTab === 'request' && <RequestScreen currentUser={currentUser} onCreated={(need) => {
          setNeeds((items) => [need, ...items]);
          setActiveTab('needs');
        }} />}
        {activeTab === 'needs' && <NeedsScreen needs={needs} matches={matches} onVerify={async (needId) => {
          if (!currentUser) {
            Alert.alert('Create a verifier profile first');
            return;
          }
          if (currentUser.role !== 'VERIFIER') {
            Alert.alert('Switch to a verifier profile first');
            return;
          }
          await api.verifyNeed(needId, currentUser.id);
          await refresh();
        }} onMatch={async (needId) => {
          const nextMatches = await api.matchHelpers(needId);
          setMatches((state) => ({ ...state, [needId]: nextMatches }));
        }} />}
        {activeTab === 'impact' && <ImpactScreen impact={impact} />}
      </View>

      <View style={styles.tabBar}>
        {tabs.map((tab) => (
          <Pressable key={tab.id} style={[styles.tab, activeTab === tab.id && styles.tabActive]} onPress={() => setActiveTab(tab.id)}>
            <Ionicons name={tab.icon} size={20} color={activeTab === tab.id ? '#f7f6f0' : '#17403b'} />
            <Text style={[styles.tabText, activeTab === tab.id && styles.tabTextActive]}>{tab.label}</Text>
          </Pressable>
        ))}
      </View>
    </SafeAreaView>
  );
}

async function registerForPushNotifications(userId: string) {
  if (!Notifications.getDevicePushTokenAsync || !Constants.isDevice) {
    return;
  }
  const permissions = await Notifications.getPermissionsAsync();
  let status = permissions.status;
  if (status !== Notifications.PermissionStatus.GRANTED) {
    status = (await Notifications.requestPermissionsAsync()).status;
  }
  if (status !== Notifications.PermissionStatus.GRANTED) {
    return;
  }
  if (Platform.OS === 'android') {
    await Notifications.setNotificationChannelAsync('default', {
      name: 'default',
      importance: Notifications.AndroidImportance.HIGH
    });
  }
  const projectId = Constants.expoConfig?.extra?.eas?.projectId;
  const token = (await Notifications.getExpoPushTokenAsync({ projectId })).data;
  await api.registerDeviceToken({ userId, token, platform: Platform.OS });
}

function HomeScreen({ currentUser, onUserChanged, onLogout }: {
  currentUser: UserProfile | null;
  onUserChanged: (user: UserProfile) => void;
  onLogout: () => void;
}) {
  const [mode, setMode] = useState<'login' | 'register'>('login');
  const [role, setRole] = useState<Role>('BENEFICIARY');
  const [displayName, setDisplayName] = useState('Asha Kumar');
  const [phone, setPhone] = useState('+919876543210');
  const [email, setEmail] = useState('asha@example.com');
  const [locality, setLocality] = useState('Indiranagar');
  const [location, setLocation] = useState<LocationSelection | null>(null);
  const [line1, setLine1] = useState('');
  const [city, setCity] = useState('');
  const [state, setState] = useState('');
  const [postalCode, setPostalCode] = useState('');
  const [submitting, setSubmitting] = useState(false);

  async function reloadUser(userId: string) {
    const summary = await api.getUser(userId);
    onUserChanged(summary.profile);
  }

  async function login() {
    const normalizedPhone = phone.trim();
    if (!normalizedPhone) {
      Alert.alert('Enter your phone number');
      return;
    }
    setSubmitting(true);
    try {
      const users = await api.listUsers();
      const user = users.find((item) => item.phone.trim() === normalizedPhone);
      if (!user) {
        Alert.alert('Profile not found', 'Register this phone number first.');
        return;
      }
      onUserChanged(user);
    } catch (error) {
      Alert.alert('Login failed', error instanceof Error ? error.message : 'Try again.');
    } finally {
      setSubmitting(false);
    }
  }

  async function register() {
    const normalizedEmail = email.trim().toLowerCase();
    if (!displayName.trim() || !phone.trim() || !normalizedEmail || !locality.trim()) {
      Alert.alert('Complete the registration form');
      return;
    }
    if (!emailPattern.test(normalizedEmail)) {
      Alert.alert('Enter a valid email address');
      return;
    }
    if (location && (!line1.trim() || !city.trim() || !state.trim() || !postalCode.trim())) {
      Alert.alert('Complete the selected address');
      return;
    }
    setSubmitting(true);
    try {
      const user = await api.createUser({
        role,
        displayName: displayName.trim(),
        phone: phone.trim(),
        email: normalizedEmail,
        locality: locality.trim(),
        ...(location ? {
          address: {
            line1: line1.trim(),
            city: city.trim(),
            state: state.trim(),
            postalCode: postalCode.trim(),
            country: location.country ?? 'IN',
            latitude: location.latitude,
            longitude: location.longitude,
            serviceRadiusKm: 10
          }
        } : {}),
        helpAreas: role === 'HELPER' ? ['MEDICAL', 'FOOD_SHELTER'] : [],
        preferences: {
          preferredLanguage: 'en',
          notificationChannels: ['SMS', 'PUSH'],
          consentShareProfile: role !== 'BENEFICIARY',
          consentContact: true,
          consentDataProcessing: true
        }
      });
      onUserChanged(user);
    } catch (error) {
      Alert.alert('Registration failed', error instanceof Error ? error.message : 'Try again.');
    } finally {
      setSubmitting(false);
    }
  }

  async function requestOtp() {
    if (!currentUser) {
      return;
    }
    setSubmitting(true);
    try {
      await api.createSession({ userId: currentUser.id, channel: 'SMS', subject: currentUser.phone });
      Alert.alert('OTP requested', 'The gateway forwarded the session request to the user service.');
    } catch (error) {
      Alert.alert('OTP request failed', error instanceof Error ? error.message : 'Try again.');
    } finally {
      setSubmitting(false);
    }
  }

  async function shareConsent() {
    if (!currentUser) {
      return;
    }
    setSubmitting(true);
    try {
      await api.updatePreferences(currentUser.id, {
        preferredLanguage: 'en',
        notificationChannels: ['SMS', 'PUSH'],
        consentShareProfile: true,
        consentContact: true,
        consentDataProcessing: true
      });
      await reloadUser(currentUser.id);
      Alert.alert('Consent updated');
    } catch (error) {
      Alert.alert('Consent update failed', error instanceof Error ? error.message : 'Try again.');
    } finally {
      setSubmitting(false);
    }
  }

  async function submitKyc() {
    if (!currentUser) {
      return;
    }
    setSubmitting(true);
    try {
      await api.submitKycDocument(currentUser.id, {
        documentType: 'MOBILE',
        documentUri: `mobile://${currentUser.phone}`
      });
      await reloadUser(currentUser.id);
      Alert.alert('KYC submitted', 'The user service marked the profile as in review.');
    } catch (error) {
      Alert.alert('KYC submission failed', error instanceof Error ? error.message : 'Try again.');
    } finally {
      setSubmitting(false);
    }
  }

  return (
    <ScrollView contentContainerStyle={styles.stack}>
      <Panel title="User Profile">
        {currentUser ? (
          <>
            <View style={styles.successBox}>
              <Text style={styles.successTitle}>{currentUser.displayName}</Text>
              <Text style={styles.muted}>{currentUser.role} in {currentUser.locality}</Text>
              <Text style={styles.muted}>{currentUser.phone}</Text>
              {currentUser.email && <Text style={styles.muted}>{currentUser.email}</Text>}
              <Text style={styles.muted}>Trust score {currentUser.trustScore}</Text>
              {currentUser.onboardingStatus && <Text style={styles.muted}>Onboarding {currentUser.onboardingStatus.replace('_', ' ')}</Text>}
              {currentUser.kycStatus && <Text style={styles.muted}>KYC {currentUser.kycStatus.replace('_', ' ')}</Text>}
            </View>
            <View style={styles.actions}>
              <SmallButton icon="chatbubble-ellipses-outline" label="OTP" onPress={requestOtp} />
              <SmallButton icon="shield-checkmark-outline" label="KYC" onPress={submitKyc} />
              <SmallButton icon="checkmark-done-outline" label="Consent" onPress={shareConsent} />
            </View>
            <SecondaryButton icon="log-out-outline" label="Logout" onPress={onLogout} />
          </>
        ) : (
          <>
            <SegmentedControl values={['login', 'register']} selected={mode} onSelect={(value) => setMode(value as 'login' | 'register')} />
            <Field label="Phone" value={phone} onChangeText={setPhone} keyboardType="phone-pad" />
            {mode === 'register' && (
              <>
                <SegmentedControl values={['BENEFICIARY', 'HELPER', 'VERIFIER', 'ORGANIZATION', 'ADMIN']} selected={role} onSelect={(value) => setRole(value as Role)} />
                <Field label="Name" value={displayName} onChangeText={setDisplayName} />
                <Field label="Email" value={email} onChangeText={setEmail} keyboardType="email-address" autoCapitalize="none" />
                <Field label="Locality" value={locality} onChangeText={setLocality} />
                <LocationPicker
                  value={location}
                  onChange={(next) => {
                    setLocation(next);
                    if (next.locality) setLocality(next.locality);
                    if (next.line1) setLine1(next.line1);
                    if (next.city) setCity(next.city);
                    if (next.state) setState(next.state);
                    if (next.postalCode) setPostalCode(next.postalCode);
                  }}
                />
                {location && (
                  <>
                    <Field label="Address line" value={line1} onChangeText={setLine1} />
                    <Field label="City" value={city} onChangeText={setCity} />
                    <Field label="State" value={state} onChangeText={setState} />
                    <Field label="Postal code" value={postalCode} onChangeText={setPostalCode} keyboardType="numeric" />
                  </>
                )}
              </>
            )}
            <PrimaryButton
              icon={mode === 'login' ? 'log-in-outline' : 'person-add-outline'}
              label={submitting ? 'Please wait' : mode === 'login' ? 'Login' : 'Register'}
              onPress={mode === 'login' ? login : register}
              disabled={submitting}
            />
          </>
        )}
      </Panel>
    </ScrollView>
  );
}

function RequestScreen({ currentUser, onCreated }: { currentUser: UserProfile | null; onCreated: (need: NeedRequest) => void }) {
  const [category, setCategory] = useState<NeedCategory>('MEDICAL');
  const [urgency, setUrgency] = useState<Urgency>('HIGH');
  const [description, setDescription] = useState('Need medicine support for seven days.');
  const [locality, setLocality] = useState(currentUser?.locality ?? 'Indiranagar');
  const [location, setLocation] = useState<LocationSelection | null>(null);

  async function submit() {
    if (!currentUser) {
      Alert.alert('Create a beneficiary profile first');
      return;
    }
    try {
      const need = await api.createNeed({
        beneficiaryId: currentUser.id,
        category,
        urgency,
        description,
        locality,
        documents: [],
        latitude: location?.latitude,
        longitude: location?.longitude
      });
      onCreated(need);
    } catch (error) {
      Alert.alert('Request failed', error instanceof Error ? error.message : 'Try again.');
    }
  }

  return (
    <ScrollView contentContainerStyle={styles.stack}>
      <Panel title="New Help Request">
        <SegmentedControl values={categories} selected={category} onSelect={(value) => setCategory(value as NeedCategory)} />
        <SegmentedControl values={urgencies} selected={urgency} onSelect={(value) => setUrgency(value as Urgency)} />
        <Field label="Locality" value={locality} onChangeText={setLocality} />
        <LocationPicker
          value={location}
          onChange={(next) => {
            setLocation(next);
            if (next.locality) setLocality(next.locality);
          }}
        />
        <Field label="Description" value={description} onChangeText={setDescription} multiline />
        <PrimaryButton icon="send-outline" label="Submit request" onPress={submit} />
      </Panel>
    </ScrollView>
  );
}

function NeedsScreen({ needs, matches, onVerify, onMatch }: {
  needs: NeedRequest[];
  matches: Record<string, HelperMatch[]>;
  onVerify: (needId: string) => Promise<void>;
  onMatch: (needId: string) => Promise<void>;
}) {
  return (
    <FlatList
      contentContainerStyle={styles.stack}
      data={needs}
      keyExtractor={(item) => item.id}
      ListHeaderComponent={<NeedsMap needs={needs} />}
      ListEmptyComponent={<Text style={styles.empty}>No needs synced yet.</Text>}
      renderItem={({ item }) => (
        <View style={styles.needCard}>
          <View style={styles.rowBetween}>
            <Text style={styles.needTitle}>{item.category.replace('_', ' ')}</Text>
            <Text style={styles.status}>{item.status}</Text>
          </View>
          <Text style={styles.muted}>{item.locality} · {item.urgency}</Text>
          <Text style={styles.body}>{item.description}</Text>
          <View style={styles.actions}>
            <SmallButton icon="shield-checkmark-outline" label="Verify" onPress={() => onVerify(item.id)} />
            <SmallButton icon="people-outline" label="Match" onPress={() => onMatch(item.id)} />
          </View>
          {(matches[item.id] ?? []).map((match) => (
            <View key={match.helperId} style={styles.matchRow}>
              <Text style={styles.matchName}>{match.displayName}</Text>
              <Text style={styles.muted}>{match.score}% · {match.reason}</Text>
            </View>
          ))}
        </View>
      )}
    />
  );
}

function NeedsMap({ needs }: { needs: NeedRequest[] }) {
  const mapRef = useRef<MapView>(null);
  const mappedNeeds = needs.filter((need) => need.latitude != null && need.longitude != null);

  useEffect(() => {
    if (mappedNeeds.length > 0) {
      if (mappedNeeds.length === 1) {
        mapRef.current?.animateToRegion({
          latitude: mappedNeeds[0].latitude!,
          longitude: mappedNeeds[0].longitude!,
          latitudeDelta: 0.08,
          longitudeDelta: 0.08
        }, 1000);
      } else {
        mapRef.current?.fitToCoordinates(
          mappedNeeds.map(n => ({ latitude: n.latitude!, longitude: n.longitude! })),
          { edgePadding: { top: 50, right: 50, bottom: 50, left: 50 }, animated: true }
        );
      }
    }
  }, [mappedNeeds.length]);

  if (mappedNeeds.length === 0) {
    return null;
  }
  const first = mappedNeeds[0];
  return (
    <View style={styles.mapCard}>
      <Text style={styles.panelTitle}>Needs near you</Text>
      <MapView
        ref={mapRef}
        provider={Platform.OS === 'android' ? PROVIDER_GOOGLE : undefined}
        style={styles.map}
        initialRegion={{
          latitude: first.latitude!,
          longitude: first.longitude!,
          latitudeDelta: 0.08,
          longitudeDelta: 0.08
        }}
      >
        {mappedNeeds.map((need) => (
          <Marker
            key={need.id}
            coordinate={{ latitude: need.latitude!, longitude: need.longitude! }}
            title={need.category.replace('_', ' ')}
            description={`${need.locality} · ${need.urgency}`}
          />
        ))}
      </MapView>
    </View>
  );
}

function LocationPicker({ value, onChange }: {
  value: LocationSelection | null;
  onChange: (selection: LocationSelection) => void;
}) {
  const mapRef = useRef<MapView>(null);
  const [region, setRegion] = useState<Region>(
    value ? { ...value, latitudeDelta: 0.08, longitudeDelta: 0.08 } : defaultRegion
  );
  const [locating, setLocating] = useState(false);

  async function selectLocation(coordinates: Coordinates) {
    const nextRegion = { ...region, ...coordinates };
    setRegion(nextRegion);
    mapRef.current?.animateToRegion(nextRegion, 1000);

    try {
      const places = await Location.reverseGeocodeAsync(coordinates);
      const place = places[0];
      onChange({
        ...coordinates,
        locality: place?.district ?? place?.city ?? place?.subregion ?? undefined,
        line1: [place?.name ?? undefined, place?.street ?? undefined].filter(Boolean).join(' ') || undefined,
        city: place?.city ?? place?.subregion ?? undefined,
        state: place?.region ?? undefined,
        postalCode: place?.postalCode ?? undefined,
        country: place?.isoCountryCode ?? 'IN'
      });
    } catch {
      onChange(coordinates);
    }
  }

  async function useCurrentLocation() {
    setLocating(true);
    try {
      if (!(await Location.hasServicesEnabledAsync())) {
        if (Platform.OS === 'android') {
          try {
            await Location.enableNetworkProviderAsync();
          } catch {
            // The user can still choose a point directly on the map.
          }
        }
        if (!(await Location.hasServicesEnabledAsync())) {
          Alert.alert(
            'Location services are off',
            'Enable device location services, or use the map center as the request location.',
            [
              { text: 'Cancel', style: 'cancel' },
              {
                text: 'Use map center',
                onPress: () => void selectLocation({
                  latitude: region.latitude,
                  longitude: region.longitude
                })
              }
            ]
          );
          return;
        }
      }
      const permission = await Location.requestForegroundPermissionsAsync();
      if (permission.status !== Location.PermissionStatus.GRANTED) {
        Alert.alert('Location permission required', 'Allow location access to select your current position.');
        return;
      }
      const lastKnown = await Location.getLastKnownPositionAsync({
        maxAge: 5 * 60 * 1000,
        requiredAccuracy: 1000
      });
      const current = lastKnown ?? await Location.getCurrentPositionAsync({
        accuracy: Location.Accuracy.Balanced
      });
      await selectLocation({
        latitude: current.coords.latitude,
        longitude: current.coords.longitude
      });
    } catch {
      Alert.alert(
        'Unable to get location',
        'The device has not provided a location yet. Enable GPS or choose a point on the map.',
        [
          { text: 'Cancel', style: 'cancel' },
          {
            text: 'Use map center',
            onPress: () => void selectLocation({
              latitude: region.latitude,
              longitude: region.longitude
            })
          }
        ]
      );
    } finally {
      setLocating(false);
    }
  }

  function onMapPress(event: MapPressEvent) {
    void selectLocation(event.nativeEvent.coordinate);
  }

  return (
    <View style={styles.locationPicker}>
      <View style={styles.rowBetween}>
        <Text style={styles.label}>Location</Text>
        <Pressable style={styles.locationButton} onPress={useCurrentLocation} disabled={locating}>
          <Ionicons name="locate-outline" size={16} color="#17403b" />
          <Text style={styles.smallButtonText}>{locating ? 'Locating' : 'Use current'}</Text>
        </Pressable>
      </View>
      <MapView
        ref={mapRef}
        provider={Platform.OS === 'android' ? PROVIDER_GOOGLE : undefined}
        style={styles.map}
        initialRegion={region}
        onPress={onMapPress}
      >
        {value && <Marker coordinate={value} />}
      </MapView>
      <Text style={styles.muted}>
        {value ? `${value.latitude.toFixed(5)}, ${value.longitude.toFixed(5)}` : 'Tap the map or use your current location.'}
      </Text>
    </View>
  );
}

function ImpactScreen({ impact }: { impact: ImpactSummary | null }) {
  const stats = impact ? [
    ['Users', impact.totalUsers],
    ['Needs', impact.totalNeeds],
    ['Verified', impact.verifiedNeeds],
    ['Commitments', impact.commitments],
    ['Closed', impact.closedCases]
  ] : [];

  return (
    <View style={styles.statsGrid}>
      {stats.map(([label, value]) => (
        <View key={label} style={styles.statTile}>
          <Text style={styles.statValue}>{value}</Text>
          <Text style={styles.muted}>{label}</Text>
        </View>
      ))}
    </View>
  );
}

function Panel({ title, children }: { title: string; children: React.ReactNode }) {
  return (
    <View style={styles.panel}>
      <Text style={styles.panelTitle}>{title}</Text>
      {children}
    </View>
  );
}

function Field(props: {
  label: string;
  value: string;
  onChangeText: (value: string) => void;
  multiline?: boolean;
  keyboardType?: 'default' | 'phone-pad' | 'email-address' | 'numeric';
  autoCapitalize?: 'none' | 'sentences' | 'words' | 'characters';
}) {
  return (
    <View style={styles.field}>
      <Text style={styles.label}>{props.label}</Text>
      <TextInput
        style={[styles.input, props.multiline && styles.textArea]}
        value={props.value}
        onChangeText={props.onChangeText}
        multiline={props.multiline}
        keyboardType={props.keyboardType ?? 'default'}
        autoCapitalize={props.autoCapitalize}
      />
    </View>
  );
}

function SegmentedControl({ values, selected, onSelect }: { values: string[]; selected: string; onSelect: (value: string) => void }) {
  return (
    <View style={styles.segments}>
      {values.map((value) => (
        <Pressable key={value} style={[styles.segment, selected === value && styles.segmentActive]} onPress={() => onSelect(value)}>
          <Text style={[styles.segmentText, selected === value && styles.segmentTextActive]} numberOfLines={1}>{value.replace('_', ' ')}</Text>
        </Pressable>
      ))}
    </View>
  );
}

function PrimaryButton({ icon, label, onPress, disabled }: {
  icon: keyof typeof Ionicons.glyphMap;
  label: string;
  onPress: () => void;
  disabled?: boolean;
}) {
  return (
    <Pressable style={[styles.primaryButton, disabled && styles.buttonDisabled]} onPress={onPress} disabled={disabled}>
      <Ionicons name={icon} size={20} color="#f7f6f0" />
      <Text style={styles.primaryButtonText}>{label}</Text>
    </Pressable>
  );
}

function SecondaryButton({ icon, label, onPress }: { icon: keyof typeof Ionicons.glyphMap; label: string; onPress: () => void }) {
  return (
    <Pressable style={styles.secondaryButton} onPress={onPress}>
      <Ionicons name={icon} size={20} color="#17403b" />
      <Text style={styles.secondaryButtonText}>{label}</Text>
    </Pressable>
  );
}

function SmallButton({ icon, label, onPress }: { icon: keyof typeof Ionicons.glyphMap; label: string; onPress: () => void }) {
  return (
    <Pressable style={styles.smallButton} onPress={onPress}>
      <Ionicons name={icon} size={16} color="#17403b" />
      <Text style={styles.smallButtonText}>{label}</Text>
    </Pressable>
  );
}

const styles = StyleSheet.create({
  screen: { flex: 1, backgroundColor: '#f7f6f0' },
  header: { paddingHorizontal: 16, paddingTop: 12, paddingBottom: 10, flexDirection: 'row', justifyContent: 'space-between', alignItems: 'center' },
  headerTitleRow: { flexDirection: 'row', alignItems: 'center', gap: 10 },
  logo: { width: 44, height: 44 },
  title: { fontSize: 22, fontWeight: '900', color: '#17403b' },
  subtitle: { color: '#6f746d', fontSize: 12, marginTop: -2 },
  iconButton: { width: 44, height: 44, borderRadius: 8, borderWidth: 1, borderColor: '#d8d5c9', alignItems: 'center', justifyContent: 'center' },
  content: { flex: 1 },
  stack: { padding: 16, gap: 14 },
  panel: { backgroundColor: '#ffffff', borderRadius: 8, padding: 16, borderWidth: 1, borderColor: '#e3dfd2', gap: 12 },
  panelTitle: { fontSize: 18, fontWeight: '800', color: '#17403b' },
  field: { gap: 6 },
  label: { color: '#4e5c57', fontWeight: '700' },
  input: { minHeight: 46, borderRadius: 8, borderWidth: 1, borderColor: '#d8d5c9', paddingHorizontal: 12, backgroundColor: '#fbfaf5', color: '#182c2a' },
  locationPicker: { gap: 8 },
  locationButton: { minHeight: 34, borderRadius: 8, borderWidth: 1, borderColor: '#cfd7cf', paddingHorizontal: 10, flexDirection: 'row', alignItems: 'center', gap: 5 },
  mapCard: { backgroundColor: '#ffffff', borderRadius: 8, borderWidth: 1, borderColor: '#e3dfd2', padding: 12, gap: 10 },
  map: { height: 190, borderRadius: 8 },
  textArea: { minHeight: 110, paddingTop: 12, textAlignVertical: 'top' },
  segments: { flexDirection: 'row', flexWrap: 'wrap', gap: 8 },
  segment: { minHeight: 36, borderRadius: 8, borderWidth: 1, borderColor: '#d8d5c9', paddingHorizontal: 10, alignItems: 'center', justifyContent: 'center', maxWidth: '48%' },
  segmentActive: { backgroundColor: '#17403b', borderColor: '#17403b' },
  segmentText: { color: '#17403b', fontSize: 12, fontWeight: '700' },
  segmentTextActive: { color: '#f7f6f0' },
  primaryButton: { minHeight: 48, borderRadius: 8, backgroundColor: '#17403b', alignItems: 'center', justifyContent: 'center', flexDirection: 'row', gap: 8 },
  buttonDisabled: { opacity: 0.65 },
  primaryButtonText: { color: '#f7f6f0', fontWeight: '800' },
  secondaryButton: { minHeight: 48, borderRadius: 8, borderWidth: 1, borderColor: '#cfd7cf', alignItems: 'center', justifyContent: 'center', flexDirection: 'row', gap: 8 },
  secondaryButtonText: { color: '#17403b', fontWeight: '800' },
  successBox: { backgroundColor: '#eef5ef', borderRadius: 8, padding: 14, gap: 4 },
  successTitle: { color: '#17403b', fontSize: 17, fontWeight: '800' },
  muted: { color: '#6f746d' },
  body: { color: '#253835', marginTop: 10, lineHeight: 20 },
  needCard: { backgroundColor: '#ffffff', borderRadius: 8, borderWidth: 1, borderColor: '#e3dfd2', padding: 14 },
  rowBetween: { flexDirection: 'row', alignItems: 'center', justifyContent: 'space-between', gap: 10 },
  needTitle: { color: '#17403b', fontWeight: '800', fontSize: 16, flex: 1 },
  status: { color: '#8b4b13', fontWeight: '800', fontSize: 12 },
  actions: { flexDirection: 'row', gap: 8, marginTop: 12 },
  smallButton: { height: 36, borderRadius: 8, borderWidth: 1, borderColor: '#cfd7cf', paddingHorizontal: 10, flexDirection: 'row', alignItems: 'center', gap: 6 },
  smallButtonText: { color: '#17403b', fontWeight: '800', fontSize: 12 },
  matchRow: { marginTop: 10, paddingTop: 10, borderTopWidth: 1, borderTopColor: '#eee9dc' },
  matchName: { color: '#17403b', fontWeight: '800' },
  empty: { color: '#6f746d', textAlign: 'center', marginTop: 40 },
  statsGrid: { padding: 16, flexDirection: 'row', flexWrap: 'wrap', gap: 12 },
  statTile: { width: '47%', minHeight: 104, backgroundColor: '#ffffff', borderRadius: 8, borderWidth: 1, borderColor: '#e3dfd2', alignItems: 'center', justifyContent: 'center' },
  statValue: { color: '#17403b', fontSize: 32, fontWeight: '900' },
  tabBar: { flexDirection: 'row', padding: 10, gap: 8, borderTopWidth: 1, borderTopColor: '#e3dfd2', backgroundColor: '#fffdf8' },
  tab: { flex: 1, minHeight: 48, borderRadius: 8, alignItems: 'center', justifyContent: 'center' },
  tabActive: { backgroundColor: '#17403b' },
  tabText: { color: '#17403b', fontSize: 11, fontWeight: '800', marginTop: 2 },
  tabTextActive: { color: '#f7f6f0' }
});
