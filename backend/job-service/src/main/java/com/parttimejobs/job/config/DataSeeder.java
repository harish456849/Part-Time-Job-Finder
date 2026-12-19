package com.parttimejobs.job.config;

import com.parttimejobs.job.model.Job;
import com.parttimejobs.job.model.PayType;
import com.parttimejobs.job.model.Shift;
import com.parttimejobs.job.repository.JobRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.temporal.ChronoUnit;

/**
 * Seeds the demo catalogue. The demo poster snapshot matches the account
 * created by auth-service (id 2, poster@parttime.local), so the poster
 * dashboard and applicant emails work without a permanent cross-service FK.
 */
@Component
public class DataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    private static final long DEMO_POSTER_ID = 2L;
    private static final String DEMO_POSTER_NAME = "Priya Patel (Demo Employer)";
    private static final String DEMO_POSTER_EMAIL = "poster@parttime.local";

    private final JobRepository jobRepository;
    private final boolean enabled;

    public DataSeeder(JobRepository jobRepository,
                      @Value("${app.seed-demo-data:true}") boolean enabled) {
        this.jobRepository = jobRepository;
        this.enabled = enabled;
    }

    @Override
    public void run(String... args) {
        if (!enabled || jobRepository.count() > 0) {
            return;
        }

        seed("Delivery Partner (Evening Shift)", "Swiggy", "Delivery",
                "Deliver food orders around Indiranagar during the dinner rush. Flexible days, weekly payouts, and a friendly rider community. Bring your own two-wheeler.",
                "Bengaluru", "Indiranagar", "120", PayType.HOURLY, 20, Shift.EVENING,
                "riders@swiggy.example", "+91 90000 10001", 30);

        seed("Weekend Math Tutor", "Bright Minds Academy", "Tutoring",
                "Teach Maths to classes 8-10 on Saturdays and Sundays. Strong fundamentals required. Great for college students who enjoy explaining concepts.",
                "Mumbai", "Andheri West", "500", PayType.HOURLY, 6, Shift.FLEXIBLE,
                "tutors@brightminds.example", "+91 90000 10002", 90);

        seed("Retail Sales Associate", "Trends", "Retail",
                "Assist customers, arrange displays and handle billing at our FC Road store. Full training provided. Ideal for students with afternoon availability.",
                "Pune", "FC Road", "9000", PayType.MONTHLY, 24, Shift.AFTERNOON,
                "careers@trends.example", "+91 90000 10003", 150);

        seed("Barista (Part-Time)", "Cafe Coffee Day", "Food & Beverage",
                "Learn to brew coffee and serve customers in a fast-paced cafe. Morning shifts, free beverages on duty, and a fun team.",
                "Bengaluru", "Koramangala", "150", PayType.HOURLY, 18, Shift.MORNING,
                "jobs@ccd.example", "+91 90000 10004", 240);

        seed("Data Entry Assistant", "QuickBooks Services", "Office & Admin",
                "Enter invoices and update spreadsheets from home. Basic typing speed of 30 WPM required. Flexible hours, laptop needed.",
                "Delhi", "Nehru Place", "8000", PayType.MONTHLY, 20, Shift.FLEXIBLE,
                "hr@quickbooks.example", "+91 90000 10005", 300);

        seed("Event Steward (Weekends)", "EventPro", "Events",
                "Support guests, manage entry and help with setup at weekend events and exhibitions. Smart appearance and good communication needed.",
                "Hyderabad", "HITEC City", "800", PayType.DAILY, 8, Shift.EVENING,
                "staffing@eventpro.example", "+91 90000 10006", 420);

        seed("Warehouse Picker", "Blinkit", "Warehouse",
                "Pick and pack grocery orders for quick delivery. Night shift with attendance bonus. No experience required.",
                "Bengaluru", "Whitefield", "130", PayType.HOURLY, 25, Shift.NIGHT,
                "hiring@blinkit.example", "+91 90000 10007", 540);

        seed("Frontend Freelance Developer", "StartupHub", "Tech & Freelance",
                "Build responsive React pages for early-stage startups. Portfolio required. Work remotely on your own schedule.",
                "Remote", "Work from home", "800", PayType.HOURLY, 10, Shift.FLEXIBLE,
                "gigs@startuphub.example", "+91 90000 10008", 600);

        seed("Hotel Housekeeping", "Lemon Tree Hotels", "Hospitality",
                "Maintain clean and tidy guest rooms and common areas. Morning shift with meals provided. Training on the job.",
                "Mumbai", "Powai", "700", PayType.DAILY, 16, Shift.MORNING,
                "people@lemontree.example", "+91 90000 10009", 720);

        seed("Home Cleaning Staff", "Urban Company", "Cleaning",
                "Provide home cleaning services to nearby customers. Choose your own slots and earn per job. Kit provided.",
                "Delhi", "Saket", "400", PayType.DAILY, 12, Shift.FLEXIBLE,
                "partners@urbancompany.example", "+91 90000 10010", 900);

        seed("Social Media Assistant", "Digital Nest", "Office & Admin",
                "Create simple posts, schedule content and reply to comments for local brands. Good with Canva and Instagram.",
                "Pune", "Hinjewadi", "6000", PayType.MONTHLY, 10, Shift.FLEXIBLE,
                "hello@digitalnest.example", "+91 90000 10011", 1080);

        seed("Cafe Server (Weekend)", "Third Wave Coffee", "Food & Beverage",
                "Take orders and serve guests on Saturday and Sunday afternoons. Friendly attitude and a willingness to learn is all you need.",
                "Hyderabad", "Jubilee Hills", "140", PayType.HOURLY, 12, Shift.AFTERNOON,
                "team@thirdwave.example", "+91 90000 10012", 1260);

        log.info("Seeded {} demo jobs for poster {}", jobRepository.count(), DEMO_POSTER_EMAIL);
    }

    private void seed(String title, String company, String category, String description,
                      String city, String location, String payAmount, PayType payType,
                      int hoursPerWeek, Shift shift, String email, String phone,
                      long minutesAgo) {
        Job job = new Job();
        job.setTitle(title);
        job.setCompany(company);
        job.setCategory(category);
        job.setDescription(description);
        job.setCity(city);
        job.setLocation(location);
        job.setPayAmount(new BigDecimal(payAmount));
        job.setPayType(payType);
        job.setHoursPerWeek(hoursPerWeek);
        job.setShift(shift);
        job.setContactEmail(email);
        job.setContactPhone(phone);
        job.setActive(true);
        job.setPostedAt(Instant.now().minus(minutesAgo, ChronoUnit.MINUTES));
        job.setPosterId(DEMO_POSTER_ID);
        job.setPosterName(DEMO_POSTER_NAME);
        job.setPosterEmail(DEMO_POSTER_EMAIL);
        jobRepository.save(job);
    }
}
