import { Routes } from '@angular/router';
import { adminGuard, authGuard, guestGuard } from './core/auth/auth.guard';
import { AppShellComponent } from './layout/app-shell/app-shell.component';

export const routes: Routes = [
  {
    path: 'auth',
    canActivate: [guestGuard],
    loadComponent: () => import('./features/auth/auth.component').then((m) => m.AuthComponent)
  },
  {
    path: '',
    component: AppShellComponent,
    canActivate: [authGuard],
    children: [
      { path: '', pathMatch: 'full', redirectTo: 'dashboard' },
      {
        path: 'dashboard',
        loadComponent: () => import('./features/dashboard/dashboard.component').then((m) => m.DashboardComponent)
      },
      {
        path: 'calendario',
        loadComponent: () => import('./features/calendario/calendario.component').then((m) => m.CalendarioComponent)
      },
      {
        path: 'eventos',
        loadComponent: () => import('./features/eventos/eventos-lista/eventos-lista.component').then((m) => m.EventosListaComponent)
      },
      {
        path: 'planos',
        loadComponent: () => import('./features/planos/planos.component').then((m) => m.PlanosComponent)
      },
      {
        path: 'usuarios',
        canActivate: [adminGuard],
        loadComponent: () => import('./features/usuarios/usuarios.component').then((m) => m.UsuariosComponent)
      }
    ]
  },
  { path: '**', redirectTo: 'dashboard' }
];
