<script setup lang="ts">
import { ref, onMounted, computed, watch } from 'vue'
import { useI18n } from 'vue-i18n'
import { dataApi, type CountryLifeExpectancy } from '@/api/data'
import CountryGlobe from '@/components/CountryGlobe.vue'

const { t, te, locale } = useI18n()

// 安全翻译区域名称，未找到翻译时返回原始名称
function translateRegion(region: string): string {
  const key = `countryData.regionNames.${region}`
  return te(key) ? t(key) : (locale.value === 'zh-CN' ? ({ 'European Union': '欧盟' }[region] || region) : region)
}
const zhCountryNameFallbacks: Record<string, string> = {
  'China': '中国',
  'Japan': '日本',
  'Republic of Korea': '韩国',
  'Democratic People\'s Republic of Korea': '朝鲜',
  'India': '印度',
  'Singapore': '新加坡',
  'Thailand': '泰国',
  'Indonesia': '印度尼西亚',
  'Malaysia': '马来西亚',
  'Philippines': '菲律宾',
  'Viet Nam': '越南',
  'Myanmar': '缅甸',
  'Bangladesh': '孟加拉国',
  'Pakistan': '巴基斯坦',
  'Nepal': '尼泊尔',
  'Sri Lanka': '斯里兰卡',
  'Cambodia': '柬埔寨',
  'Lao People\'s Democratic Republic': '老挝',
  'Mongolia': '蒙古',
  'Afghanistan': '阿富汗',
  'Bhutan': '不丹',
  'Maldives': '马尔代夫',
  'Brunei Darussalam': '文莱',
  'Kazakhstan': '哈萨克斯坦',
  'Uzbekistan': '乌兹别克斯坦',
  'Turkmenistan': '土库曼斯坦',
  'Kyrgyzstan': '吉尔吉斯斯坦',
  'Tajikistan': '塔吉克斯坦',
  'Russian Federation': '俄罗斯',
  'France': '法国',
  'Germany': '德国',
  'Italy': '意大利',
  'Spain': '西班牙',
  'Portugal': '葡萄牙',
  'Netherlands': '荷兰',
  'Belgium': '比利时',
  'Sweden': '瑞典',
  'Norway': '挪威',
  'Finland': '芬兰',
  'Denmark': '丹麦',
  'Switzerland': '瑞士',
  'Austria': '奥地利',
  'Poland': '波兰',
  'Czech Republic': '捷克',
  'Czechia': '捷克',
  'Hungary': '匈牙利',
  'Romania': '罗马尼亚',
  'Greece': '希腊',
  'Ireland': '爱尔兰',
  'Ukraine': '乌克兰',
  'United Kingdom': '英国',
  'United Kingdom of Great Britain and Northern Ireland': '英国',
  'United States': '美国',
  'United States of America': '美国',
  'Canada': '加拿大',
  'Mexico': '墨西哥',
  'Brazil': '巴西',
  'Argentina': '阿根廷',
  'Chile': '智利',
  'Colombia': '哥伦比亚',
  'Peru': '秘鲁',
  'Uruguay': '乌拉圭',
  'South Africa': '南非',
  'Egypt': '埃及',
  'Nigeria': '尼日利亚',
  'Kenya': '肯尼亚',
  'Ethiopia': '埃塞俄比亚',
  'Ghana': '加纳',
  'Morocco': '摩洛哥',
  'Algeria': '阿尔及利亚',
  'Tunisia': '突尼斯',
  'Libya': '利比亚',
  'Saudi Arabia': '沙特阿拉伯',
  'United Arab Emirates': '阿联酋',
  'Iran (Islamic Republic of)': '伊朗',
  'Iraq': '伊拉克',
  'Israel': '以色列',
  'Jordan': '约旦',
  'Lebanon': '黎巴嫩',
  'Syrian Arab Republic': '叙利亚',
  'Yemen': '也门',
  'Oman': '阿曼',
  'Kuwait': '科威特',
  'Qatar': '卡塔尔',
  'Bahrain': '巴林',
  'Turkey': '土耳其',
  'Türkiye': '土耳其',
  'Georgia': '格鲁吉亚',
  'Armenia': '亚美尼亚',
  'Azerbaijan': '阿塞拜疆',
  'Australia': '澳大利亚',
  'New Zealand': '新西兰',
  'Fiji': '斐济',
  'Papua New Guinea': '巴布亚新几内亚',
  'Solomon Islands': '所罗门群岛',
  'Vanuatu': '瓦努阿图',
  'Samoa': '萨摩亚',
  'Tonga': '汤加',
  'Kiribati': '基里巴斯',
  'Micronesia (Federated States of)': '密克罗尼西亚'
}

const zhCountryNameSupplemental: Record<string, string> = {
  'Albania': '阿尔巴尼亚',
  'Angola': '安哥拉',
  'Belarus': '白俄罗斯',
  'Belize': '伯利兹',
  'Benin': '贝宁',
  'Bolivia (Plurinational State of)': '玻利维亚',
  'Bosnia and Herzegovina': '波斯尼亚和黑塞哥维那',
  'Botswana': '博茨瓦纳',
  'Bulgaria': '保加利亚',
  'Burkina Faso': '布基纳法索',
  'Cabo Verde': '佛得角',
  'Cameroon': '喀麦隆',
  'Central African Republic': '中非共和国',
  'Chad': '乍得',
  'Comoros': '科摩罗',
  'Congo': '刚果',
  'Costa Rica': '哥斯达黎加',
  'Croatia': '克罗地亚',
  'Cuba': '古巴',
  'Cyprus': '塞浦路斯',
  'Democratic Republic of the Congo': '刚果（金）',
  'Djibouti': '吉布提',
  'Dominican Republic': '多米尼加',
  'Ecuador': '厄瓜多尔',
  'El Salvador': '萨尔瓦多',
  'Equatorial Guinea': '赤道几内亚',
  'Eritrea': '厄立特里亚',
  'Estonia': '爱沙尼亚',
  'Eswatini': '斯威士兰',
  'Gabon': '加蓬',
  'Gambia': '冈比亚',
  'Guatemala': '危地马拉',
  'Guinea': '几内亚',
  'Guinea-Bissau': '几内亚比绍',
  'Guyana': '圭亚那',
  'Haiti': '海地',
  'Honduras': '洪都拉斯',
  'Iceland': '冰岛',
  'Jamaica': '牙买加',
  'Latvia': '拉脱维亚',
  'Lesotho': '莱索托',
  'Liberia': '利比里亚',
  'Lithuania': '立陶宛',
  'Luxembourg': '卢森堡',
  'Madagascar': '马达加斯加',
  'Malawi': '马拉维',
  'Mali': '马里',
  'Malta': '马耳他',
  'Mauritania': '毛里塔尼亚',
  'Montenegro': '黑山',
  'Mozambique': '莫桑比克',
  'Namibia': '纳米比亚',
  'Nicaragua': '尼加拉瓜',
  'Niger': '尼日尔',
  'North Macedonia': '北马其顿',
  'Panama': '巴拿马',
  'Paraguay': '巴拉圭',
  'Republic of Moldova': '摩尔多瓦',
  'Rwanda': '卢旺达',
  'Senegal': '塞内加尔',
  'Serbia': '塞尔维亚',
  'Sierra Leone': '塞拉利昂',
  'Slovakia': '斯洛伐克',
  'Slovenia': '斯洛文尼亚',
  'Somalia': '索马里',
  'Sudan': '苏丹',
  'Suriname': '苏里南',
  'Timor-Leste': '东帝汶',
  'Togo': '多哥',
  'Trinidad and Tobago': '特立尼达和多巴哥',
  'Uganda': '乌干达',
  'United Republic of Tanzania': '坦桑尼亚',
  'Venezuela (Bolivarian Republic of)': '委内瑞拉',
  'Zambia': '赞比亚',
  'Zimbabwe': '津巴布韦'
}

function translateCountry(name: string): string {
  if (!name) {
    return ''
  }
  return locale.value === 'zh-CN'
    ? (zhCountryNameFallbacks[name] || zhCountryNameSupplemental[name] || name)
    : name
}

const loading = ref(false)
const dataList = ref<CountryLifeExpectancy[]>([])
const regions = ref<string[]>([])
const years = ref<number[]>([])

const pagination = ref({
  pageNum: 1,
  pageSize: 10,
  total: 0,
  totalPage: 0
})

const filters = ref({
  region: '',
  year: null as number | null,
  country: ''
})
const regionStats = ref<CountryLifeExpectancy[]>([])
const globeLoading = ref(false)

const regionConfigs = [
  { match: /asia|亚洲/i, lat: 34, lon: 100, color: '#3B82F6' },
  { match: /europe|欧洲/i, lat: 54, lon: 15, color: '#22C55E' },
  { match: /africa|非洲/i, lat: 1, lon: 20, color: '#F59E0B' },
  { match: /north\s*america|北美/i, lat: 40, lon: -100, color: '#A855F7' },
  { match: /south\s*america|南美/i, lat: -15, lon: -60, color: '#EF4444' },
  { match: /oceania|australia|大洋|澳/i, lat: -25, lon: 140, color: '#14B8A6' },
  { match: /middle\s*east|中东/i, lat: 27, lon: 45, color: '#F97316' },
  { match: /central\s*america|中美/i, lat: 15, lon: -85, color: '#EC4899' }
]

const fallbackRegion = { lat: 0, lon: 0, color: '#94A3B8' }

function resolveRegionConfig(region: string) {
  const normalized = (region || '').toLowerCase()
  const match = regionConfigs.find(config => config.match.test(normalized))
  return match ? { lat: match.lat, lon: match.lon, color: match.color } : fallbackRegion
}

function resolveRegionStatsYear() {
  return filters.value.year ?? years.value[0] ?? 2015
}

const regionSummary = computed(() => {
  const regionMap = new Map<string, { region: string; total: number; count: number; lat: number; lon: number; color: string }>()
  regionStats.value.forEach(item => {
    const regionName = item.regionReq || item.region || 'Unknown'
    const config = resolveRegionConfig(regionName)
    if (!regionMap.has(regionName)) {
      regionMap.set(regionName, { region: regionName, total: 0.0, count: 0, ...config })
    }
    const entry = regionMap.get(regionName)!
    entry.total += item.lifeExpectancy || 0.0
    entry.count +=1
  })
  return Array.from(regionMap.values())
    .map(entry => ({
      region: entry.region,
      displayName: translateRegion(entry.region),
      avgLifespan: entry.count ? entry.total / entry.count : 0.0,
      count: entry.count,
      lat: entry.lat,
      lon: entry.lon,
      color: entry.color
    }))
    .sort((a, b) => b.avgLifespan - a.avgLifespan)
})

const maxAvgLifespan = computed(() => {
  const values = regionSummary.value.map(item => item.avgLifespan)
  return values.length ? Math.max(...values) : 1
})

// 国家名称 -> 经纬度映射（使用 countryReq 标准化名称）
const countryCoords: Record<string, { lat: number; lon: number }> = {
  // 亚洲
  'China': { lat: 35.9, lon: 104.2 }, 'Japan': { lat: 36.2, lon: 138.3 },
  'Republic of Korea': { lat: 35.9, lon: 127.8 }, 'India': { lat: 20.6, lon: 78.9 },
  'Singapore': { lat: 1.4, lon: 103.8 }, 'Thailand': { lat: 15.9, lon: 100.9 },
  'Indonesia': { lat: -0.8, lon: 113.9 }, 'Malaysia': { lat: 4.2, lon: 101.9 },
  'Philippines': { lat: 12.9, lon: 121.8 }, 'Viet Nam': { lat: 14.1, lon: 108.3 },
  'Myanmar': { lat: 19.8, lon: 96.1 }, 'Bangladesh': { lat: 23.7, lon: 90.4 },
  'Pakistan': { lat: 30.4, lon: 69.3 }, 'Nepal': { lat: 28.4, lon: 84.1 },
  'Sri Lanka': { lat: 7.9, lon: 80.8 }, 'Cambodia': { lat: 12.6, lon: 105.0 },
  "Lao People's Democratic Republic": { lat: 19.9, lon: 102.5 },
  'Mongolia': { lat: 46.9, lon: 103.8 }, 'Afghanistan': { lat: 33.9, lon: 67.7 },
  'Timor-Leste': { lat: -8.9, lon: 126.0 }, 'Bhutan': { lat: 27.5, lon: 90.4 },
  'Maldives': { lat: 3.2, lon: 73.2 }, 'Brunei Darussalam': { lat: 4.5, lon: 114.7 },
  "Democratic People's Republic of Korea": { lat: 40.3, lon: 127.5 },
  // 欧洲
  'United Kingdom of Great Britain and Northern Ireland': { lat: 55.4, lon: -3.4 },
  'United Kingdom': { lat: 55.4, lon: -3.4 },
  'France': { lat: 46.2, lon: 2.2 }, 'Germany': { lat: 51.2, lon: 10.5 },
  'Italy': { lat: 41.9, lon: 12.6 }, 'Spain': { lat: 40.5, lon: -3.7 },
  'Portugal': { lat: 39.4, lon: -8.2 }, 'Netherlands': { lat: 52.1, lon: 5.3 },
  'Belgium': { lat: 50.8, lon: 4.5 }, 'Sweden': { lat: 60.1, lon: 18.6 },
  'Norway': { lat: 60.5, lon: 8.5 }, 'Finland': { lat: 61.9, lon: 25.7 },
  'Denmark': { lat: 56.3, lon: 9.5 }, 'Switzerland': { lat: 46.8, lon: 8.2 },
  'Austria': { lat: 47.5, lon: 14.6 }, 'Poland': { lat: 51.9, lon: 19.1 },
  'Czech Republic': { lat: 49.8, lon: 15.5 }, 'Czechia': { lat: 49.8, lon: 15.5 },
  'Hungary': { lat: 47.2, lon: 19.5 }, 'Romania': { lat: 45.9, lon: 25.0 },
  'Bulgaria': { lat: 42.7, lon: 25.5 }, 'Greece': { lat: 39.1, lon: 21.8 },
  'Ireland': { lat: 53.4, lon: -8.2 }, 'Croatia': { lat: 45.1, lon: 15.2 },
  'Slovakia': { lat: 48.7, lon: 19.7 }, 'Slovenia': { lat: 46.2, lon: 14.8 },
  'Lithuania': { lat: 55.2, lon: 23.9 }, 'Latvia': { lat: 56.9, lon: 24.1 },
  'Estonia': { lat: 58.6, lon: 25.0 }, 'Iceland': { lat: 64.1, lon: -18.1 },
  'Russian Federation': { lat: 61.5, lon: 105.3 }, 'Ukraine': { lat: 48.4, lon: 31.2 },
  'Serbia': { lat: 44.0, lon: 21.0 }, 'Bosnia and Herzegovina': { lat: 43.9, lon: 17.7 },
  'Albania': { lat: 41.2, lon: 20.2 }, 'North Macedonia': { lat: 41.5, lon: 21.7 },
  'Montenegro': { lat: 42.7, lon: 19.4 }, 'Malta': { lat: 35.9, lon: 14.4 },
  'Cyprus': { lat: 35.1, lon: 33.4 }, 'Luxembourg': { lat: 49.8, lon: 6.1 },
  'Belarus': { lat: 53.7, lon: 27.9 }, 'Republic of Moldova': { lat: 47.4, lon: 28.4 },
  // 北美洲
  'United States of America': { lat: 37.1, lon: -95.7 },
  'United States': { lat: 37.1, lon: -95.7 },
  'Canada': { lat: 56.1, lon: -106.3 }, 'Mexico': { lat: 23.6, lon: -102.6 },
  'Cuba': { lat: 21.5, lon: -77.8 }, 'Guatemala': { lat: 15.8, lon: -90.2 },
  'Honduras': { lat: 15.2, lon: -86.2 }, 'Nicaragua': { lat: 12.9, lon: -85.2 },
  'Costa Rica': { lat: 9.7, lon: -83.8 }, 'Panama': { lat: 8.5, lon: -80.8 },
  'Jamaica': { lat: 18.1, lon: -77.3 }, 'Haiti': { lat: 19.1, lon: -72.3 },
  'Dominican Republic': { lat: 18.7, lon: -70.2 }, 'El Salvador': { lat: 13.8, lon: -88.9 },
  'Trinidad and Tobago': { lat: 10.7, lon: -61.2 }, 'Belize': { lat: 17.2, lon: -88.5 },
  // 南美洲
  'Brazil': { lat: -14.2, lon: -51.9 }, 'Argentina': { lat: -38.4, lon: -63.6 },
  'Chile': { lat: -35.7, lon: -71.5 }, 'Colombia': { lat: 4.6, lon: -74.3 },
  'Peru': { lat: -9.2, lon: -75.0 }, 'Venezuela (Bolivarian Republic of)': { lat: 6.4, lon: -66.6 },
  'Ecuador': { lat: -1.8, lon: -78.2 }, 'Bolivia (Plurinational State of)': { lat: -16.3, lon: -63.6 },
  'Paraguay': { lat: -23.4, lon: -58.4 }, 'Uruguay': { lat: -32.5, lon: -55.8 },
  'Guyana': { lat: 5.0, lon: -58.9 }, 'Suriname': { lat: 3.9, lon: -56.0 },
  // 非洲
  'South Africa': { lat: -30.6, lon: 22.9 }, 'Egypt': { lat: 26.8, lon: 30.8 },
  'Nigeria': { lat: 9.1, lon: 8.7 }, 'Kenya': { lat: -0.02, lon: 37.9 },
  'Ethiopia': { lat: 9.1, lon: 40.5 }, 'Ghana': { lat: 7.9, lon: -1.0 },
  'United Republic of Tanzania': { lat: -6.4, lon: 34.9 }, 'Morocco': { lat: 31.8, lon: -7.1 },
  'Algeria': { lat: 28.0, lon: 1.7 }, 'Tunisia': { lat: 34.0, lon: 9.5 },
  'Libya': { lat: 26.3, lon: 17.2 }, 'Sudan': { lat: 12.9, lon: 30.2 },
  'Democratic Republic of the Congo': { lat: -4.0, lon: 21.8 },
  'Angola': { lat: -11.2, lon: 17.9 }, 'Mozambique': { lat: -18.7, lon: 35.5 },
  'Madagascar': { lat: -18.8, lon: 46.9 }, 'Cameroon': { lat: 7.4, lon: 12.4 },
  "Côte d'Ivoire": { lat: 7.5, lon: -5.5 }, 'Senegal': { lat: 14.5, lon: -14.5 },
  'Uganda': { lat: 1.4, lon: 32.3 }, 'Zimbabwe': { lat: -19.0, lon: 29.2 },
  'Zambia': { lat: -13.1, lon: 27.8 }, 'Rwanda': { lat: -1.9, lon: 29.9 },
  'Mali': { lat: 17.6, lon: -4.0 }, 'Burkina Faso': { lat: 12.3, lon: -1.6 },
  'Niger': { lat: 17.6, lon: 8.1 }, 'Chad': { lat: 15.5, lon: 18.7 },
  'Malawi': { lat: -13.3, lon: 34.3 }, 'Somalia': { lat: 5.2, lon: 46.2 },
  'Botswana': { lat: -22.3, lon: 24.7 }, 'Namibia': { lat: -22.6, lon: 18.5 },
  'Sierra Leone': { lat: 8.5, lon: -11.8 }, 'Liberia': { lat: 6.4, lon: -9.4 },
  'Central African Republic': { lat: 6.6, lon: 20.9 }, 'Congo': { lat: -0.2, lon: 15.8 },
  'Gabon': { lat: -0.8, lon: 11.6 }, 'Equatorial Guinea': { lat: 1.7, lon: 10.3 },
  'Eritrea': { lat: 15.2, lon: 39.8 }, 'Djibouti': { lat: 11.6, lon: 43.1 },
  'Benin': { lat: 9.3, lon: 2.3 }, 'Togo': { lat: 8.6, lon: 1.2 },
  'Guinea': { lat: 9.9, lon: -9.7 }, 'Guinea-Bissau': { lat: 11.8, lon: -15.2 },
  'Mauritania': { lat: 21.0, lon: -10.9 }, 'Lesotho': { lat: -29.6, lon: 28.2 },
  'Eswatini': { lat: -26.5, lon: 31.5 }, 'Gambia': { lat: 13.4, lon: -15.3 },
  'Cabo Verde': { lat: 16.0, lon: -24.0 }, 'Comoros': { lat: -11.9, lon: 43.9 },
  // 大洋洲
  'Australia': { lat: -25.3, lon: 133.8 }, 'New Zealand': { lat: -40.9, lon: 174.9 },
  'Fiji': { lat: -18.0, lon: 179.0 }, 'Papua New Guinea': { lat: -6.3, lon: 143.9 },
  'Solomon Islands': { lat: -9.6, lon: 160.0 }, 'Vanuatu': { lat: -15.4, lon: 166.9 },
  'Samoa': { lat: -13.8, lon: -172.0 }, 'Tonga': { lat: -21.2, lon: -175.2 },
  'Kiribati': { lat: 1.9, lon: -157.5 }, 'Micronesia (Federated States of)': { lat: 7.4, lon: 150.6 },
  // 中东
  'Saudi Arabia': { lat: 23.9, lon: 45.1 }, 'United Arab Emirates': { lat: 23.4, lon: 53.8 },
  'Iran (Islamic Republic of)': { lat: 32.4, lon: 53.7 },
  'Iraq': { lat: 33.2, lon: 43.7 }, 'Israel': { lat: 31.0, lon: 34.9 },
  'Jordan': { lat: 30.6, lon: 36.2 }, 'Lebanon': { lat: 33.9, lon: 35.9 },
  'Syrian Arab Republic': { lat: 34.8, lon: 39.0 }, 'Yemen': { lat: 15.6, lon: 48.5 },
  'Oman': { lat: 21.5, lon: 55.9 }, 'Kuwait': { lat: 29.3, lon: 47.5 },
  'Qatar': { lat: 25.4, lon: 51.2 }, 'Bahrain': { lat: 26.1, lon: 50.6 },
  'Turkey': { lat: 39.0, lon: 35.2 }, 'Türkiye': { lat: 39.0, lon: 35.2 },
  'Georgia': { lat: 42.3, lon: 43.4 }, 'Armenia': { lat: 40.1, lon: 45.0 },
  'Azerbaijan': { lat: 40.1, lon: 47.6 }, 'Kazakhstan': { lat: 48.0, lon: 68.0 },
  'Uzbekistan': { lat: 41.4, lon: 64.6 }, 'Turkmenistan': { lat: 39.0, lon: 59.6 },
  'Kyrgyzstan': { lat: 41.2, lon: 74.8 }, 'Tajikistan': { lat: 38.9, lon: 71.3 },
}

const globePoints = computed(() => {
  return regionStats.value
    .filter((item: any) => {
      const name = item.countryReq || item.country
      return name && countryCoords[name]
    })
    .map((item: any) => {
      const name = item.countryReq || item.country
      const coords = countryCoords[name]
      const regionName = item.regionReq || item.region || 'Unknown'
      const config = resolveRegionConfig(regionName)
      return {
        id: item.id || name,
        label: name,
        displayName: translateCountry(name),
        lat: coords.lat,
        lon: coords.lon,
        value: item.lifeExpectancy || 0,
        color: config.color,
        region: regionName
      }
    })
})

const regionStatsYear = computed(() => resolveRegionStatsYear())

async function loadRegionStats() {
  globeLoading.value = true
  try {
    const year = resolveRegionStatsYear()
    const res = await dataApi.getRegionStats(year)
    if (res.code === 200) {
      const payload: any = res.data
      const list = Array.isArray(payload?.data) ? payload.data : (Array.isArray(payload) ? payload : [])
      regionStats.value = list
    }
  } catch (error) {
    console.error('Failed to load region stats:', error)
  } finally {
    globeLoading.value = false
  }
}


onMounted(async () => {
  await Promise.all([
    loadData(),
    loadFilters()
  ])
  await loadRegionStats()
})

watch(() => filters.value.year, () => {
  loadRegionStats()
})

async function loadFilters() {
  try {
    const [regionsRes, yearsRes] = await Promise.all([
      dataApi.getCountryRegions(),
      dataApi.getCountryYears()
    ])
    if (regionsRes.code === 200) regions.value = regionsRes.data
    if (yearsRes.code === 200) years.value = yearsRes.data
  } catch (error) {
    console.error('Failed to load filters:', error)
  }
}

async function loadData() {
  loading.value = true
  try {
    const res = await dataApi.getCountryPage({
      pageNum: pagination.value.pageNum,
      pageSize: pagination.value.pageSize,
      region: filters.value.region || undefined,
      year: filters.value.year || undefined,
      country: filters.value.country || undefined
    })
    if (res.code === 200) {
      dataList.value = res.data.records
      pagination.value.total = res.data.totalRow
      pagination.value.totalPage = res.data.totalPage
    }
  } catch (error) {
    console.error('Failed to load data:', error)
  } finally {
    loading.value = false
  }
}

function handleSearch() {
  pagination.value.pageNum = 1
  loadData()
}

function handleReset() {
  filters.value = { region: '', year: null, country: '' }
  pagination.value.pageNum = 1
  loadData()
}

function handlePageChange(page: number) {
  pagination.value.pageNum = page
  loadData()
}

function getRankColor(rank: number): string {
  if (rank <= 3) return 'text-warning font-bold'
  if (rank <= 10) return 'text-primary font-medium'
  return 'text-text-sub dark:text-slate-400'
}
</script>

<template>
  <div class="flex flex-col gap-8 pb-8">
    <!-- 页面标题 -->
    <div class="flex flex-wrap justify-between items-end gap-4 animate-fade-up">
      <div class="flex flex-col gap-2">
        <h1 class="text-text-main dark:text-white text-4xl font-black leading-tight tracking-[-0.033em] flex items-center gap-3">
          <span class="material-symbols-outlined text-5xl text-primary">public</span>
          {{ t('countryData.title') }}
        </h1>
        <p class="text-text-sub dark:text-slate-400 text-base font-normal leading-normal">
          {{ t('countryData.subtitle') }}
        </p>
      </div>
    </div>
    
    <!-- 筛选区域 -->
    <!-- Global Visualization -->
    <div
      class="bg-white dark:bg-slate-800 rounded-xl border border-slate-100 dark:border-slate-700 shadow-sm p-6 animate-fade-up"
      style="animation-delay: 60ms"
    >
      <div class="flex flex-wrap items-start justify-between gap-4 mb-6">
        <div class="flex flex-col gap-2">
          <h2 class="text-text-main dark:text-white text-2xl font-bold flex items-center gap-2">
            <span class="material-symbols-outlined text-primary">public</span>
            {{ t('countryData.globeTitle') }}
          </h2>
          <p class="text-text-sub dark:text-slate-400 text-sm">
            {{ t('countryData.globeSubtitle') }}
          </p>
        </div>
        <div class="flex items-center gap-2 text-xs text-text-sub dark:text-slate-400">
          <span class="material-symbols-outlined text-sm">drag_indicator</span>
          {{ t('countryData.globeHint') }}
        </div>
      </div>
      <div class="grid lg:grid-cols-3 gap-6" style="height: 560px">
        <div class="lg:col-span-2 h-full">
          <CountryGlobe :points="globePoints" :loading="globeLoading" />
        </div>
        <div class="lg:col-span-1 flex flex-col gap-3 overflow-y-auto pr-1">
          <div class="flex items-center justify-between">
            <h3 class="text-sm font-semibold text-text-main dark:text-white">{{ t('countryData.globeLegend') }}</h3>
            <span class="text-xs text-text-sub dark:text-slate-400">{{ regionStatsYear }}</span>
          </div>
          <div v-if="regionSummary.length === 0" class="flex-1 flex items-center justify-center text-sm text-text-sub dark:text-slate-400">
            {{ t('countryData.globeEmpty') }}
          </div>
          <div v-else class="space-y-3">
            <div
              v-for="item in regionSummary"
              :key="item.region"
              class="rounded-lg border border-slate-100 dark:border-slate-700/60 p-3"
            >
              <div class="flex items-center justify-between gap-3">
                 <div class="flex items-center gap-2">
                   <span class="size-2.5 rounded-full" :style="{ backgroundColor: item.color }"></span>
                   <span class="text-sm font-medium text-text-main dark:text-white">{{ item.displayName }}</span>
                 </div>
                 <span class="text-sm font-semibold text-primary">{{ item.avgLifespan.toFixed(1) }}</span>
               </div>
               <div class="mt-2 text-xs text-text-sub dark:text-slate-400 flex items-center justify-between">
                 <span>{{ t('countryData.globeAvg') }}: {{ item.avgLifespan.toFixed(1) }}</span>
                 <span>{{ item.count }} {{ t('countryData.globeCountries') }}</span>
               </div>
              <div class="mt-2 h-1.5 rounded-full bg-slate-100 dark:bg-slate-700/60 overflow-hidden">
                <div
                  class="h-full rounded-full"
                  :style="{ width: Math.max((item.avgLifespan / maxAvgLifespan) * 100, 6) + '%', backgroundColor: item.color }"
                ></div>
              </div>
            </div>
          </div>
        </div>
      </div>
    </div>

    <div 
      class="bg-white dark:bg-slate-800 rounded-xl border border-slate-100 dark:border-slate-700 shadow-sm p-6 animate-fade-up"
      style="animation-delay: 100ms"
    >
      <div class="flex items-center gap-2 mb-4">
        <span class="material-symbols-outlined text-primary">filter_alt</span>
        <h3 class="text-text-main dark:text-white text-lg font-bold">{{ t('common.filter') }}</h3>
      </div>
      <div class="grid md:grid-cols-4 gap-4">
        <div>
          <label class="block text-sm font-medium text-text-main dark:text-white mb-2 flex items-center gap-1">
            <span class="material-symbols-outlined text-sm">location_on</span>
            {{ t('countryData.region') }}
          </label>
          <select 
            v-model="filters.region" 
            class="w-full px-4 py-2.5 rounded-lg border border-slate-200 dark:border-slate-600 bg-white dark:bg-slate-700 text-text-main dark:text-white focus:outline-none focus:ring-2 focus:ring-primary/50 transition-all"
          >
            <option value="">{{ t('countryData.allRegions') }}</option>
            <option v-for="r in regions" :key="r" :value="r">{{ translateRegion(r) }}</option>
          </select>
        </div>
        <div>
          <label class="block text-sm font-medium text-text-main dark:text-white mb-2 flex items-center gap-1">
            <span class="material-symbols-outlined text-sm">calendar_today</span>
            {{ t('countryData.year') }}
          </label>
          <select 
            v-model="filters.year" 
            class="w-full px-4 py-2.5 rounded-lg border border-slate-200 dark:border-slate-600 bg-white dark:bg-slate-700 text-text-main dark:text-white focus:outline-none focus:ring-2 focus:ring-primary/50 transition-all"
          >
            <option :value="null">{{ t('countryData.allYears') }}</option>
            <option v-for="y in years" :key="y" :value="y">{{ y }}</option>
          </select>
        </div>
        <div>
          <label class="block text-sm font-medium text-text-main dark:text-white mb-2 flex items-center gap-1">
            <span class="material-symbols-outlined text-sm">flag</span>
            {{ t('countryData.countryCode') }}
          </label>
          <input
            v-model="filters.country"
            type="text"
            class="w-full px-4 py-2.5 rounded-lg border border-slate-200 dark:border-slate-600 bg-white dark:bg-slate-700 text-text-main dark:text-white placeholder:text-text-sub focus:outline-none focus:ring-2 focus:ring-primary/50 transition-all"
            :placeholder="t('countryData.countryCodePlaceholder')"
          />
        </div>
        <div class="flex items-end gap-2">
          <button 
            @click="handleSearch" 
            class="flex-1 flex items-center justify-center gap-2 px-4 py-2.5 bg-primary text-white rounded-lg hover:bg-primary/90 transition-all shadow-sm hover:shadow-md"
          >
            <span class="material-symbols-outlined text-lg">search</span>
            {{ t('common.search') }}
          </button>
          <button 
            @click="handleReset" 
            class="px-4 py-2.5 bg-slate-100 dark:bg-slate-700 text-text-main dark:text-white rounded-lg hover:bg-slate-200 dark:hover:bg-slate-600 transition-all"
          >
            <span class="material-symbols-outlined text-lg">refresh</span>
          </button>
        </div>
      </div>
    </div>
    
    <!-- 数据表格 -->
    <div 
      class="bg-white dark:bg-slate-800 rounded-xl border border-slate-100 dark:border-slate-700 shadow-sm overflow-hidden animate-fade-up"
      style="animation-delay: 200ms"
    >
      <div class="overflow-x-auto">
        <table class="w-full">
          <thead class="bg-slate-50 dark:bg-slate-700/50">
            <tr>
              <th class="px-6 py-4 text-left text-sm font-semibold text-text-main dark:text-white">
                <div class="flex items-center gap-1">
                  <span class="material-symbols-outlined text-sm">trophy</span>
                  {{ t('countryData.rank') }}
                </div>
              </th>
              <th class="px-6 py-4 text-left text-sm font-semibold text-text-main dark:text-white">
                <div class="flex items-center gap-1">
                  <span class="material-symbols-outlined text-sm">flag</span>
                  {{ t('countryData.country') }}
                </div>
              </th>
              <th class="px-6 py-4 text-left text-sm font-semibold text-text-main dark:text-white">
                <div class="flex items-center gap-1">
                  <span class="material-symbols-outlined text-sm">location_on</span>
                  {{ t('countryData.region') }}
                </div>
              </th>
              <th class="px-6 py-4 text-left text-sm font-semibold text-text-main dark:text-white">
                <div class="flex items-center gap-1">
                  <span class="material-symbols-outlined text-sm">calendar_today</span>
                  {{ t('countryData.year') }}
                </div>
              </th>
              <th class="px-6 py-4 text-right text-sm font-semibold text-text-main dark:text-white">
                <div class="flex items-center justify-end gap-1">
                  <span class="material-symbols-outlined text-sm">favorite</span>
                  {{ t('countryData.avgLifespan') }}
                </div>
              </th>
              <th class="px-6 py-4 text-right text-sm font-semibold text-text-main dark:text-white">
                <div class="flex items-center justify-end gap-1">
                  <span class="material-symbols-outlined text-sm">male</span>
                  成人死亡率
                </div>
              </th>
              <th class="px-6 py-4 text-right text-sm font-semibold text-text-main dark:text-white">
                <div class="flex items-center justify-end gap-1">
                  <span class="material-symbols-outlined text-sm">payments</span>
                  人均GDP
                </div>
              </th>
              <th class="px-6 py-4 text-right text-sm font-semibold text-text-main dark:text-white">
                <div class="flex items-center justify-end gap-1">
                  <span class="material-symbols-outlined text-sm">school</span>
                  受教育年限
                </div>
              </th>
            </tr>
          </thead>
          <tbody class="divide-y divide-slate-100 dark:divide-slate-700">
            <tr v-if="loading">
              <td colspan="8" class="px-6 py-12 text-center">
                <div class="flex flex-col items-center gap-3">
                  <div class="animate-spin rounded-full h-8 w-8 border-4 border-primary border-t-transparent"></div>
                  <span class="text-text-sub dark:text-slate-400">{{ t('common.loading') }}</span>
                </div>
              </td>
            </tr>
            <tr v-else-if="dataList.length === 0">
              <td colspan="8" class="px-6 py-12 text-center">
                <div class="flex flex-col items-center gap-3">
                  <span class="material-symbols-outlined text-4xl text-slate-300 dark:text-slate-600">inbox</span>
                  <span class="text-text-sub dark:text-slate-400">{{ t('common.noData') }}</span>
                </div>
              </td>
            </tr>
            <tr 
              v-else
              v-for="(item, index) in dataList" 
              :key="item.id"
              class="hover:bg-primary/5 dark:hover:bg-primary/10 transition-colors group"
            >
              <td class="px-6 py-4">
                <div class="flex items-center gap-2">
                  <span 
                    v-if="(pagination.pageNum - 1) * pagination.pageSize + index + 1 <= 3"
                    class="material-symbols-outlined text-warning"
                  >emoji_events</span>
                  <span :class="getRankColor((pagination.pageNum - 1) * pagination.pageSize + index + 1)">
                    {{ (pagination.pageNum - 1) * pagination.pageSize + index + 1 }}
                  </span>
                </div>
              </td>
              <td class="px-6 py-4">
                <div class="font-medium text-text-main dark:text-white group-hover:text-primary transition-colors">{{ translateCountry(item.countryReq || item.country) }}</div>
              </td>
              <td class="px-6 py-4">
                <span class="px-2.5 py-1 rounded-full text-xs font-medium bg-primary/10 text-primary">{{ translateRegion(item.regionReq || item.region || '') }}</span>
              </td>
              <td class="px-6 py-4 text-text-main dark:text-white">{{ item.year }}</td>
              <td class="px-6 py-4 text-right">
                <span class="text-lg font-bold text-primary">{{ item.lifeExpectancy }}</span>
              </td>
              <td class="px-6 py-4 text-right text-text-main dark:text-white">{{ item.adultMortality }}</td>
              <td class="px-6 py-4 text-right text-text-main dark:text-white">{{ item.gdpPerCapita }}</td>
              <td class="px-6 py-4 text-right text-success font-medium">{{ item.schooling }}</td>
            </tr>
          </tbody>
        </table>
      </div>
      
      <!-- 分页 -->
      <div class="px-6 py-4 border-t border-slate-100 dark:border-slate-700 flex flex-wrap items-center justify-between gap-4 bg-slate-50/50 dark:bg-slate-700/30">
        <div class="text-sm text-text-sub dark:text-slate-400 flex items-center gap-2">
          <span class="material-symbols-outlined text-sm">description</span>
          {{ t('countryData.total') }} <span class="font-bold text-primary">{{ pagination.total }}</span> {{ t('countryData.records') }}，
          {{ t('countryData.page') }} <span class="font-bold text-primary">{{ pagination.pageNum }}</span>/{{ pagination.totalPage }}
        </div>
        <div class="flex gap-2">
          <button 
            @click="handlePageChange(pagination.pageNum - 1)"
            :disabled="pagination.pageNum <= 1"
            class="flex items-center gap-1 px-4 py-2 rounded-lg border border-slate-200 dark:border-slate-600 text-sm disabled:opacity-50 disabled:cursor-not-allowed hover:bg-slate-100 dark:hover:bg-slate-700 transition-all text-text-main dark:text-white"
          >
            <span class="material-symbols-outlined text-sm">chevron_left</span>
            {{ t('countryData.prevPage') }}
          </button>
          <button 
            @click="handlePageChange(pagination.pageNum + 1)"
            :disabled="pagination.pageNum >= pagination.totalPage"
            class="flex items-center gap-1 px-4 py-2 rounded-lg border border-slate-200 dark:border-slate-600 text-sm disabled:opacity-50 disabled:cursor-not-allowed hover:bg-slate-100 dark:hover:bg-slate-700 transition-all text-text-main dark:text-white"
          >
            {{ t('countryData.nextPage') }}
            <span class="material-symbols-outlined text-sm">chevron_right</span>
          </button>
        </div>
      </div>
    </div>

    <!-- Footer Spacer -->
  </div>
</template>

<style scoped>
@keyframes fadeUp {
  0% {
    opacity: 0;
    transform: translateY(30px);
  }
  100% {
    opacity: 1;
    transform: translateY(0);
  }
}

.animate-fade-up {
  animation: fadeUp 0.7s ease-out both;
}
</style>
