import { HttpClient } from '@angular/common/http';
import { Component } from '@angular/core';

@Component({
  selector: 'app-chatbot',
  templateUrl: './chatbot.component.html',
  styleUrl: './chatbot.component.scss'
})
export class ChatbotComponent {
  open = false;
  message = '';
  messages: any[] = [];

  constructor(private http: HttpClient) {}

  toggle() {
    this.open = !this.open;
  }

  send() {
    if (!this.message.trim()) return;

    this.messages.push({ sender: 'user', text: this.message });

    this.http.post<any>('http://localhost:8082/api/chat', {
      message: this.message
    }).subscribe(res => {
      this.messages.push({ sender: 'bot', text: res.reply });
    });

    this.message = '';
  }
}


