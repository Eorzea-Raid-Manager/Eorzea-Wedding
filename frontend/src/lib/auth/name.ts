/** 다른 사람에게 보여 주는 이름. 서버가 있으면 게임 안 표기처럼 '닉네임@서버'. */
export function displayName(user: { nickname: string; world?: string | null }): string {
  return user.world ? `${user.nickname}@${user.world}` : user.nickname;
}
