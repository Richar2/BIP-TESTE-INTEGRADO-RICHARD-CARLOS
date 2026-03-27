import { Injectable } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Observable } from 'rxjs';
import { Beneficio, BeneficioCreate, TransferenciaRequest, TransferenciaResponse } from '../models/beneficio.model';

@Injectable({
  providedIn: 'root'
})
export class BeneficioService {

  private readonly apiUrl = '/api/v1/beneficios';
  private readonly transferenciasUrl = '/api/v1/transferencias';

  constructor(private http: HttpClient) {}

  listar(): Observable<Beneficio[]> {
    return this.http.get<Beneficio[]>(this.apiUrl);
  }

  buscar(id: number): Observable<Beneficio> {
    return this.http.get<Beneficio>(`${this.apiUrl}/${id}`);
  }

  criar(beneficio: BeneficioCreate): Observable<Beneficio> {
    return this.http.post<Beneficio>(this.apiUrl, beneficio);
  }

  atualizar(id: number, beneficio: BeneficioCreate): Observable<Beneficio> {
    return this.http.put<Beneficio>(`${this.apiUrl}/${id}`, beneficio);
  }

  deletar(id: number): Observable<void> {
    return this.http.delete<void>(`${this.apiUrl}/${id}`);
  }

  transferir(transferencia: TransferenciaRequest): Observable<TransferenciaResponse> {
    return this.http.post<TransferenciaResponse>(`${this.apiUrl}/transferencias`, transferencia);
  }

  listarTransferencias(): Observable<TransferenciaResponse[]> {
    return this.http.get<TransferenciaResponse[]>(this.transferenciasUrl);
  }
}
