export interface Category {
  id: string;
  user_id: string;
  name: string;
  created_at: string;
  updated_at: string;
}

export interface Bookmark {
  id: string;
  user_id: string;
  category_id: string | null;
  url: string;
  domain: string;
  title: string;
  note: string;
  tags: string[];
  is_favorite: boolean;
  created_at: string;
  updated_at: string;
}

export interface BookmarkInput {
  url: string;
  domain: string;
  title: string;
  note: string;
  category_id: string | null;
  tags: string[];
  is_favorite: boolean;
}

export type ScopeFilter = 'all' | 'favorites' | 'uncategorized';
