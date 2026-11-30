import type { components } from '../generated/schema';

export type Schemas = components['schemas'];

// O의 키가 T에 없으면 컴파일이 실패한다. 백엔드가 필드 이름을 바꾸면 여기서 걸린다.
export type With<T, O extends { [K in keyof O]: K extends keyof T ? unknown : never }> = Omit<T, keyof O> & O;

// 같은 인터페이스를 구현한 응답 레코드들을 하나로 합친다. 한쪽에만 있는 필드는 선택이 된다.
export type Merged<A, B> = Pick<A | B, keyof A & keyof B> & Partial<Omit<A, keyof B>> & Partial<Omit<B, keyof A>>;
