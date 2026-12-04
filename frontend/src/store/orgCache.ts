// Camada "pura" de Unidades/Localizações/Categorias (sem depender de itens/transferências/
// chamados), para que outros domínios (ex.: itens) possam resolver nomes sem import circular.
import { reactive } from 'vue'
import * as unitsApi from '@/api/units'
import * as locationsApi from '@/api/locations'
import * as categoriesApi from '@/api/categories'
import type { ApiUnidadeOrganizacional, ApiLocalizacao, ApiCategoriaItem } from '@/api/types'
import type { UnitType } from '@/data/enums'

export interface OrgUnit {
  id: string
  name: string
  type: UnitType
  parent?: string
  active: boolean
}

export interface OrgLocation {
  id: string
  name: string
  description?: string
  active: boolean
  unitId?: string
}

export interface ItemCategory {
  id: string
  name: string
  parent?: string
  active: boolean
}

function mapUnit(u: ApiUnidadeOrganizacional): OrgUnit {
  return { id: String(u.id), name: u.nome, type: u.tipo, parent: u.unidadePaiId != null ? String(u.unidadePaiId) : undefined, active: u.ativo }
}
function mapLocation(l: ApiLocalizacao): OrgLocation {
  return {
    id: String(l.id),
    name: l.nome,
    description: l.descricao ?? undefined,
    active: l.ativo,
    unitId: l.unidadeOrganizacionalId != null ? String(l.unidadeOrganizacionalId) : undefined,
  }
}
function mapCategory(c: ApiCategoriaItem): ItemCategory {
  return { id: String(c.id), name: c.nome, parent: c.categoriaPaiId != null ? String(c.categoriaPaiId) : undefined, active: c.ativo }
}

export const units: OrgUnit[] = reactive([])
export const locations: OrgLocation[] = reactive([])
export const categories: ItemCategory[] = reactive([])

export async function loadUnits() {
  const all = await unitsApi.listUnits()
  units.splice(0, units.length, ...all.map(mapUnit))
}

export async function loadLocations() {
  const data = await locationsApi.listLocations()
  locations.splice(0, locations.length, ...data.map(mapLocation))
}

export async function loadCategories() {
  const data = await categoriesApi.listCategories()
  categories.splice(0, categories.length, ...data.map(mapCategory))
}

export function unitChildren(unitId: string): OrgUnit[] {
  return units.filter((u) => u.parent === unitId)
}
export function unitDescendantIds(unitId: string): string[] {
  const direct = unitChildren(unitId).map((u) => u.id)
  return [unitId, ...direct.flatMap((id) => unitDescendantIds(id))]
}

export interface NewUnitInput {
  name: string
  type: UnitType
  parent?: string
}
export async function createUnit(data: NewUnitInput): Promise<OrgUnit> {
  const created = await unitsApi.createUnit({ nome: data.name, tipo: data.type, unidadePaiId: data.parent ? Number(data.parent) : undefined })
  const unit = mapUnit(created)
  units.push(unit)
  return unit
}
export async function updateUnit(unit: OrgUnit, data: NewUnitInput) {
  const updated = await unitsApi.updateUnit(Number(unit.id), { nome: data.name, tipo: data.type, unidadePaiId: data.parent ? Number(data.parent) : null })
  Object.assign(unit, mapUnit(updated))
}
export async function setUnitActive(unit: OrgUnit, active: boolean) {
  if (active) await unitsApi.reactivateUnit(Number(unit.id))
  else await unitsApi.inactivateUnit(Number(unit.id))
  unit.active = active
}

export interface NewLocationInput {
  name: string
  description?: string
}
export async function createLocation(data: NewLocationInput): Promise<OrgLocation> {
  const created = await locationsApi.createLocation({ nome: data.name, descricao: data.description })
  const location = mapLocation(created)
  locations.push(location)
  return location
}
export async function updateLocation(location: OrgLocation, data: NewLocationInput) {
  const updated = await locationsApi.updateLocation(Number(location.id), { nome: data.name, descricao: data.description })
  Object.assign(location, mapLocation(updated))
}
export async function setLocationActive(location: OrgLocation, active: boolean) {
  if (active) await locationsApi.reactivateLocation(Number(location.id))
  else await locationsApi.inactivateLocation(Number(location.id))
  location.active = active
}

export function categoryChildren(categoryId: string): ItemCategory[] {
  return categories.filter((c) => c.parent === categoryId)
}
export function categoryDescendantIds(categoryId: string): string[] {
  const direct = categoryChildren(categoryId).map((c) => c.id)
  return [categoryId, ...direct.flatMap((id) => categoryDescendantIds(id))]
}
/** Verifica se uma categoria (pelo nome da folha) pertence à subárvore de um ancestral. */
export function isCategoryUnder(categoryName: string, ancestorName: string): boolean {
  let current = categories.find((c) => c.name === categoryName)
  while (current) {
    if (current.name === ancestorName) return true
    current = current.parent ? categories.find((c) => c.id === current!.parent) : undefined
  }
  return false
}

export interface NewCategoryInput {
  name: string
  parent?: string
}
export async function createCategory(data: NewCategoryInput): Promise<ItemCategory> {
  const created = await categoriesApi.createCategory({ nome: data.name, categoriaPaiId: data.parent ? Number(data.parent) : undefined })
  const category = mapCategory(created)
  categories.push(category)
  return category
}
export async function updateCategory(category: ItemCategory, data: NewCategoryInput) {
  const updated = await categoriesApi.updateCategory(Number(category.id), { nome: data.name, categoriaPaiId: data.parent ? Number(data.parent) : null })
  Object.assign(category, mapCategory(updated))
}
export async function setCategoryActive(category: ItemCategory, active: boolean) {
  if (active) await categoriesApi.reactivateCategory(Number(category.id))
  else await categoriesApi.inactivateCategory(Number(category.id))
  category.active = active
}
