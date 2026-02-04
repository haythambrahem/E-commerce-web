import { Component } from '@angular/core';
import { Router } from '@angular/router';

@Component({
  selector: 'app-home',
  templateUrl: './home.component.html',
  styleUrls: ['./home.component.scss'] // corrige styleUrl → styleUrls
})
export class HomeComponent {

  constructor(private router: Router) {}

  checkLogin() {
    alert('Vous n’êtes pas connecté !');
    this.router.navigate(['/login']); // Redirection vers la page login
  }
}
