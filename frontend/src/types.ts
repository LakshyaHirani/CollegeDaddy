export type User = {
  id: string;
  email: string;
  full_name?: string;
  fullName?: string;
  role: string;
  university_id?: string;
  universityId?: string;
  university_name?: string;
  universityName?: string;
  headline?: string;
  bio?: string;
  avatar_url?: string;
  avatarUrl?: string;
};
export type Post = {
  id: string;
  content: string;
  created_at: string;
  like_count: number;
  comment_count: number;
  author_id: string;
  author_name: string;
  headline?: string;
  avatar_url?: string;
  liked: boolean;
};
export type Comment = {
  id: string;
  body: string;
  full_name: string;
  created_at: string;
};
export type Conversation = {
  id: string;
  other_user: string;
  last_message: string;
  last_message_at: string;
};
