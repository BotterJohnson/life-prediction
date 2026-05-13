export interface PageResult<T> {
  records: T[]
  pageNumber: number
  pageSize: number
  totalPage: number
  totalRow: number
}

export interface PageParams {
  pageNum?: number
  pageSize?: number
}
