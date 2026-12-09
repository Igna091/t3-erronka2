from django.contrib.auth import get_user_model
from django.test import Client, TestCase
from django.urls import reverse


class AccountSecurityTests(TestCase):
    @classmethod
    def setUpTestData(cls):
        cls.user = get_user_model().objects.create_user('writer', password='synthetic-writer-password')

    def test_rejects_external_login_destination(self):
        result = self.client.post(reverse('accounts:login'), {
            'username': 'writer', 'password': 'synthetic-writer-password', 'next': 'https://example.org/',
        })
        self.assertRedirects(result, reverse('articles:home'))

    def test_allows_same_site_login_destination(self):
        path = reverse('articles:share')
        result = self.client.post(reverse('accounts:login'), {
            'username': 'writer', 'password': 'synthetic-writer-password', 'next': path,
        })
        self.assertRedirects(result, path)

    def test_login_without_destination_redirects_home(self):
        result = self.client.post(reverse('accounts:login'), {
            'username': 'writer', 'password': 'synthetic-writer-password',
        })
        self.assertRedirects(result, reverse('articles:home'))
        self.assertIn('_auth_user_id', self.client.session)

    def test_logout_requires_post_and_csrf(self):
        client = Client(enforce_csrf_checks=True)
        client.force_login(self.user)
        url = reverse('accounts:logout')
        self.assertEqual(client.get(url).status_code, 405)
        self.assertEqual(client.post(url).status_code, 403)
        client.get(reverse('articles:home'))
        self.assertRedirects(client.post(url, {'csrfmiddlewaretoken': client.cookies['csrftoken'].value}),
                             reverse('articles:home'))
        self.assertNotIn('_auth_user_id', client.session)

    def test_admin_requires_staff(self):
        self.client.force_login(self.user)
        response = self.client.get(reverse('admin:index'))
        self.assertRedirects(response, reverse('admin:login') + '?next=' + reverse('admin:index'))
