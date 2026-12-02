import { Injectable, inject } from '@angular/core';
import { HttpClient, HttpParams } from '@angular/common/http';
import { Observable } from 'rxjs';
import { environment } from '../../../environments/environment';
import { DashboardResumoResponse, FiltroPeriodo } from '../models/api.models';

@Injectable({ providedIn: 'root' })
export class DashboardService {
  private readonly http = inject(HttpClient);
  private readonly baseUrl = `${environment.apiUrl}/dashboard`;

  obterResumo(filtro: FiltroPeriodo): Observable<DashboardResumoResponse> {
    let params = new HttpParams()
      .set('ano', filtro.ano.toString())
      .set('tipoPeriodo', filtro.tipoPeriodo);

    if (filtro.tipoPeriodo !== 'ANUAL' && filtro.numeroPeriodo != null) {
      params = params.set('numeroPeriodo', filtro.numeroPeriodo.toString());
    }

    return this.http.get<DashboardResumoResponse>(`${this.baseUrl}/resumo`, { params });
  }
}
