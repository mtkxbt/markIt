import { supabase } from './supabase.ts';
import type { Bookmark, BookmarkInput, Category } from '../types/bookmark.ts';

function requireClient() {
  if (!supabase) {
    throw new Error('Supabase is not configured yet.');
  }
  return supabase;
}

export function formatSupabaseError(error: unknown, fallback: string): string {
  if (error instanceof Error) {
    return error.message || fallback;
  }
  if (error && typeof error === 'object') {
    const errObj = error as {
      message?: string;
      details?: string;
      hint?: string;
      code?: string;
    };
    const parts = [errObj.message, errObj.hint, errObj.details].filter(
      (part): part is string => typeof part === 'string' && part.trim().length > 0,
    );
    if (parts.length > 0) {
      return errObj.code ? `${parts.join(' — ')} (${errObj.code})` : parts.join(' — ');
    }
  }
  return fallback;
}

export function isSchemaMissingError(error: unknown): boolean {
  if (!error || typeof error !== 'object') return false;
  const errObj = error as { code?: string; message?: string; status?: number };
  const msg = (errObj.message ?? '').toLowerCase();
  return (
    errObj.code === '42P01' ||
    errObj.code === 'PGRST205' ||
    msg.includes('could not find the table') ||
    msg.includes('does not exist') ||
    msg.includes('schema cache')
  );
}

export async function fetchLibraryData(userId: string): Promise<{
  categories: Category[];
  bookmarks: Bookmark[];
}> {
  const client = requireClient();

  const [catRes, bmRes] = await Promise.all([
    client
      .from('categories')
      .select('*')
      .eq('user_id', userId)
      .order('name', { ascending: true }),
    client
      .from('bookmarks')
      .select('*')
      .eq('user_id', userId)
      .order('created_at', { ascending: false })
      .limit(500),
  ]);

  if (catRes.error) throw catRes.error;
  if (bmRes.error) throw bmRes.error;

  return {
    categories: (catRes.data ?? []) as Category[],
    bookmarks: (bmRes.data ?? []) as Bookmark[],
  };
}

export async function createCategory(userId: string, name: string): Promise<Category> {
  const client = requireClient();
  const cleanName = name.trim().slice(0, 40);
  if (!cleanName) {
    throw new Error('Category name cannot be empty.');
  }

  const { data, error } = await client
    .from('categories')
    .insert({ user_id: userId, name: cleanName })
    .select()
    .single();

  if (error) {
    if (error.code === '23505') {
      throw new Error(`Category "${cleanName}" already exists.`);
    }
    throw error;
  }

  return data as Category;
}

export async function renameCategory(
  userId: string,
  categoryId: string,
  name: string,
): Promise<Category> {
  const client = requireClient();
  const cleanName = name.trim().slice(0, 40);
  if (!cleanName) {
    throw new Error('Category name cannot be empty.');
  }

  const { data, error } = await client
    .from('categories')
    .update({ name: cleanName })
    .eq('id', categoryId)
    .eq('user_id', userId)
    .select()
    .single();

  if (error) {
    if (error.code === '23505') {
      throw new Error(`Category "${cleanName}" already exists.`);
    }
    throw error;
  }

  return data as Category;
}

export async function deleteCategory(userId: string, categoryId: string): Promise<void> {
  const client = requireClient();
  const { error } = await client
    .from('categories')
    .delete()
    .eq('id', categoryId)
    .eq('user_id', userId);
  if (error) throw error;
}

export async function createBookmark(userId: string, input: BookmarkInput): Promise<Bookmark> {
  const client = requireClient();
  const { data, error } = await client
    .from('bookmarks')
    .insert({
      user_id: userId,
      url: input.url,
      domain: input.domain,
      title: input.title.trim().slice(0, 160),
      note: input.note.trim().slice(0, 500),
      category_id: input.category_id,
      tags: input.tags.slice(0, 10),
      is_favorite: input.is_favorite,
    })
    .select()
    .single();

  if (error) throw error;
  return data as Bookmark;
}

export async function updateBookmark(
  userId: string,
  bookmarkId: string,
  input: Partial<BookmarkInput>,
): Promise<Bookmark> {
  const client = requireClient();
  const payload: Record<string, unknown> = {};
  if (input.url !== undefined) payload.url = input.url;
  if (input.domain !== undefined) payload.domain = input.domain;
  if (input.title !== undefined) payload.title = input.title.trim().slice(0, 160);
  if (input.note !== undefined) payload.note = input.note.trim().slice(0, 500);
  if (input.category_id !== undefined) payload.category_id = input.category_id;
  if (input.tags !== undefined) payload.tags = input.tags.slice(0, 10);
  if (input.is_favorite !== undefined) payload.is_favorite = input.is_favorite;

  const { data, error } = await client
    .from('bookmarks')
    .update(payload)
    .eq('id', bookmarkId)
    .eq('user_id', userId)
    .select()
    .single();

  if (error) throw error;
  return data as Bookmark;
}

export async function deleteBookmark(userId: string, bookmarkId: string): Promise<void> {
  const client = requireClient();
  const { error } = await client
    .from('bookmarks')
    .delete()
    .eq('id', bookmarkId)
    .eq('user_id', userId);
  if (error) throw error;
}
