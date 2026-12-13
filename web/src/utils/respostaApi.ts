import { ApiProblemError } from '@/services/apiProblem';

export function corpoOk<T>(resposta: { status: number; data: unknown } | undefined): T | undefined {
  return resposta && resposta.status >= 200 && resposta.status < 300 ? (resposta.data as T) : undefined;
}

export function erroDaConsulta(query: {
  error: unknown;
  data: { status: number; data: unknown } | undefined;
}): unknown {
  if (query.error) return query.error;
  const resposta = query.data;
  if (resposta && resposta.status >= 400) {
    const problema = (resposta.data ?? {}) as ConstructorParameters<typeof ApiProblemError>[1];
    return new ApiProblemError(resposta.status, typeof problema === 'object' ? problema : { detail: String(problema) });
  }
  return undefined;
}
